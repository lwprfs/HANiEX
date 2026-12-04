package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaSettings
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.net.URI

/**
 * Turns the video page's player iframe (`https://<host>.xtremestream.xyz/player/index.php?data=<id>`)
 * into playable streams.
 *
 * Flow (mirrors the CloudStream provider this site was ported from):
 *  1. open the player page with the site as Referer;
 *  2. a page carrying `XSFTK.boot(...)` is "gated": use the signed-token API ([PerverZijaXsftk]);
 *     a gated page must never fall back to the tokenless `xs1.php` (that URL is a 404 decoy);
 *  3. a pre-gate page is served from the live legacy master `xs1.php?data=<id>`, or from a
 *     direct file/playlist URL found in the page.
 * HLS masters are expanded into one entry per rendition.
 */
object PerverZijaStreamResolver {

    private const val TAG = "PerverZijaResolver"

    private val FILE_REGEX = Regex("""["']?(?:file|src|hls\d*|source)["']?\s*[:=]\s*["'](https?://[^"'\s]+\.(?:m3u8|mp4)[^"'\s]*)["']""")
    private val ANY_PLAYLIST_REGEX = Regex("""https?://[^"'\s\\]+\.m3u8[^"'\s\\]*""")
    private val PACKED_REGEX = Regex(
        """\}\('(.*)',\s*(\d+),\s*(\d+),\s*'(.*?)'\.split\('\|'\)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val WORD_REGEX = Regex("""\b\w+\b""")
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")

    suspend fun resolve(playerUrl: String): List<PerverZijaStream> = withContext(Dispatchers.IO) {
        val clean = playerUrl.substringBefore('#').let { if (it.startsWith("//")) "https:$it" else it }
        val origin = originOf(clean)
        if (origin == null) {
            Log.w(TAG, "bad player url")
            return@withContext emptyList()
        }
        val siteReferer = "${PerverZijaConstants.BASE_URL}/"
        val html = runCatching { fetch(clean, siteReferer) }
            .onFailure { Log.w(TAG, "player page failed", it) }
            .getOrNull() ?: return@withContext emptyList()
        val id = clean.toHttpUrlOrNull()?.queryParameter("data")
        val playerReferer = "$origin/"

        val streams: List<PerverZijaStream> = if (PerverZijaXsftk.isGated(html)) {
            val boot = PerverZijaXsftk.boot(html, id)
            if (boot == null) {
                Log.w(TAG, "gated player without a boot call; failing closed")
                emptyList()
            } else {
                val manifest = PerverZijaXsftk.fetchManifest(
                    PerverZijaNetwork.sharedOkHttpClient, clean, origin, boot,
                )
                manifest?.let { PerverZijaXsftk.streamsFromManifest(it, playerReferer) }.orEmpty()
            }
        } else {
            legacy(html, origin, id, playerReferer)
        }
        orderByPreference(streams.flatMap(::expandHls).distinctBy { it.url })
    }

    private fun legacy(html: String, origin: String, id: String?, referer: String): List<PerverZijaStream> {
        val script = unpack(html) ?: html
        val direct = FILE_REGEX.find(script)?.groupValues?.get(1)
            ?: ANY_PLAYLIST_REGEX.find(script)?.value
        if (direct != null) return listOf(PerverZijaStream("Auto", direct, referer))
        if (id.isNullOrBlank()) return emptyList()
        return listOf(PerverZijaStream("Auto", "$origin/player/xs1.php?data=$id", referer))
    }

    private fun fetch(url: String, referer: String, origin: String? = null): String {
        val builder = Request.Builder().url(url).header("Referer", referer)
        if (origin != null) builder.header("Origin", origin)
        return PerverZijaNetwork.sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            resp.body.string()
        }
    }

    private fun originOf(url: String): String? =
        url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }

    /** Lists the renditions of an HLS master; anything else is returned unchanged. */
    private fun expandHls(stream: PerverZijaStream): List<PerverZijaStream> {
        val single = listOf(stream)
        if (stream.url.substringBefore('?').endsWith(".mp4", ignoreCase = true)) return single
        return runCatching {
            val text = fetch(stream.url, stream.referer, stream.referer.trimEnd('/'))
            if (!text.trimStart().startsWith("#EXTM3U")) return emptyList()
            if (!text.contains("#EXT-X-STREAM-INF")) return single
            val base = URI(stream.url)
            val lines = text.lines()
            val variants = mutableListOf<PerverZijaStream>()
            lines.forEachIndexed { i, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
                val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    ?.trim() ?: return@forEachIndexed
                val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                val kbps = (BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L) / 1000
                val tag = if (height > 0) "${height}p" else if (kbps > 0) "${kbps}k" else "auto"
                variants += PerverZijaStream(
                    label = tag,
                    url = base.resolve(uri).toString(),
                    referer = stream.referer,
                    height = height,
                )
            }
            if (variants.isEmpty()) return single
            variants.distinctBy { it.label }.sortedByDescending { it.height } +
                stream.copy(label = "Auto")
        }.onFailure { Log.w(TAG, "expandHls failed, using master", it) }.getOrDefault(single)
    }

    private fun orderByPreference(streams: List<PerverZijaStream>): List<PerverZijaStream> {
        if (streams.size < 2) return streams
        val target = PerverZijaSettings.preferredQuality.removeSuffix("p").toIntOrNull() ?: return streams
        val withHeight = streams.filter { it.height > 0 }
        val chosen = withHeight.filter { it.height <= target }.maxByOrNull { it.height }
            ?: withHeight.minByOrNull { it.height }
            ?: return streams
        return listOf(chosen) + streams.filter { it !== chosen }
    }

    /** Dean Edwards p.a.c.k.e.r unpacker for player pages that ship a packed script. */
    internal fun unpack(source: String): String? {
        val m = PACKED_REGEX.find(source) ?: return null
        val payload = m.groupValues[1].replace("\\'", "'")
        val radix = m.groupValues[2].toIntOrNull() ?: return null
        val count = m.groupValues[3].toIntOrNull() ?: return null
        val dict = m.groupValues[4].split('|')
        if (radix !in 2..62) return null
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        fun encode(n: Int): String {
            if (n == 0) return "0"
            var value = n
            val sb = StringBuilder()
            while (value > 0) {
                sb.append(alphabet[value % radix])
                value /= radix
            }
            return sb.reverse().toString()
        }
        val lookup = HashMap<String, String>(count)
        for (i in 0 until count) {
            val key = encode(i)
            lookup[key] = dict.getOrNull(i)?.takeIf { it.isNotEmpty() } ?: key
        }
        return WORD_REGEX.replace(payload) { lookup[it.value] ?: it.value }
    }
}
