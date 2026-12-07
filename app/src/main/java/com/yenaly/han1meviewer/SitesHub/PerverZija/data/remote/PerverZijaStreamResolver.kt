package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaSettings
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.net.URI
import java.util.Base64
import dagger.Lazy

@Singleton
class PerverZijaStreamResolver @Inject constructor(
    private val perverZijaNetwork: Lazy<PerverZijaNetwork>,
) {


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

        val gatedPlayer = PerverZijaXsftk.isGated(html)
        Log.i(TAG, "player page: host=${origin.substringAfter("://")} len=${html.length} gated=$gatedPlayer")
        val streams: List<PerverZijaStream> = if (gatedPlayer) {
            val boot = PerverZijaXsftk.boot(html, id)
            val gated = if (boot == null) {
                val at = html.indexOf("XSFTK", ignoreCase = true).coerceAtLeast(0)
                Log.w(TAG, "gated player without a boot call; around XSFTK: " +
                    html.substring(at, minOf(html.length, at + 300)).replace(Regex("\\s+"), " "))
                emptyList()
            } else {
                val client = perverZijaNetwork.get().sharedOkHttpClient
                val key = PerverZijaXsftk.fetchKey(client, clean, origin, boot)
                val manifest = PerverZijaXsftk.fetchManifest(client, clean, origin, boot)
                when {
                    manifest == null -> emptyList()
                    key != null -> PerverZijaXsftk.streamsFromCdnManifest(manifest, boot, key, playerReferer)
                        .ifEmpty { PerverZijaXsftk.streamsFromManifest(manifest, playerReferer) }
                    else -> {
                        Log.w(TAG, "no AES key; segments cannot be decrypted, trying plain manifest entries")
                        PerverZijaXsftk.streamsFromManifest(manifest, playerReferer)
                    }
                }
            }
            if (gated.isEmpty()) Log.w(TAG, "gated player produced no streams; trying direct scan")
            gated.ifEmpty { direct(html, playerReferer) }
        } else {
            legacy(html, origin, id, playerReferer)
        }
        val result = orderByPreference(finalizeStreams(streams.flatMap(::expandHls).distinctBy { it.url }))
        if (result.isEmpty()) {
            Log.w(TAG, "no streams resolved; page head: " +
                html.take(400).replace(Regex("\\s+"), " "))
        } else {
            Log.i(TAG, "resolved ${result.size} streams: " + result.joinToString { "${it.label}(${it.url.take(24)}…)" })
        }
        result
    }

    private val BANDWIDTH_BY_HEIGHT = mapOf(240 to 400_000L, 360 to 600_000L, 480 to 820_000L,
        720 to 1_600_000L, 1080 to 3_300_000L, 1440 to 6_000_000L, 2160 to 12_000_000L)

    private fun finalizeStreams(input: List<PerverZijaStream>): List<PerverZijaStream> {
        val variants = input.filter { it.height > 0 }.distinctBy { it.height }.sortedByDescending { it.height }
        val hasAuto = input.any { it.height == 0 && it.label.equals("Auto", true) }
        val withAuto = if (!hasAuto && variants.size >= 2) {
            val sb = StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n")
            variants.sortedBy { it.height }.forEach { v ->
                val bw = BANDWIDTH_BY_HEIGHT[v.height] ?: (v.height.toLong() * v.height * 3)
                sb.append("#EXT-X-STREAM-INF:BANDWIDTH=").append(bw)
                    .append(",RESOLUTION=").append(v.height * 16 / 9).append('x').append(v.height).append('\n')
                    .append(v.url).append('\n')
            }
            val master = "data:application/vnd.apple.mpegurl;base64," +
                Base64.getEncoder().encodeToString(sb.toString().toByteArray(Charsets.UTF_8))
            input + PerverZijaStream("Auto", master, variants.first().referer)
        } else input
        val seen = HashMap<String, Int>()
        return withAuto.map { s ->
            val n = (seen[s.label] ?: 0) + 1
            seen[s.label] = n
            if (n == 1) s else s.copy(label = "${s.label} #$n")
        }
    }

    private fun direct(html: String, referer: String): List<PerverZijaStream> {
        val script = (unpack(html) ?: html).replace("\\/", "/")
        val url = FILE_REGEX.find(script)?.groupValues?.get(1)
            ?: ANY_PLAYLIST_REGEX.find(script)?.value
        return if (url != null) listOf(PerverZijaStream("Auto", url, referer)) else emptyList()
    }

    private fun legacy(html: String, origin: String, id: String?, referer: String): List<PerverZijaStream> {
        direct(html, referer).let { if (it.isNotEmpty()) return it }
        if (id.isNullOrBlank()) return emptyList()
        return listOf(PerverZijaStream("Auto", "$origin/player/xs1.php?data=$id", referer))
    }

    private fun isDataUri(url: String) = url.startsWith("data:", ignoreCase = true)

    private fun decodeDataUri(url: String): String {
        val comma = url.indexOf(',')
        require(comma > 0) { "bad data uri" }
        val meta = url.substring(0, comma)
        val body = url.substring(comma + 1)
        return if (meta.endsWith(";base64", ignoreCase = true)) {
            String(Base64.getMimeDecoder().decode(body), Charsets.UTF_8)
        } else {
            java.net.URLDecoder.decode(body, "UTF-8")
        }
    }

    private fun fetch(url: String, referer: String, origin: String? = null): String {
        if (isDataUri(url)) return decodeDataUri(url)
        val builder = Request.Builder().url(url).header("Referer", referer)
        if (origin != null) builder.header("Origin", origin)
        return perverZijaNetwork.get().sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            resp.body.string()
        }
    }

    private fun originOf(url: String): String? =
        url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }

    private fun expandHls(stream: PerverZijaStream): List<PerverZijaStream> {
        val single = listOf(stream)
        if (stream.url.substringBefore('?').endsWith(".mp4", ignoreCase = true)) return single
        return runCatching {
            val text = fetch(stream.url, stream.referer, stream.referer.trimEnd('/'))
            if (!text.trimStart().startsWith("#EXTM3U")) {
                Log.w(TAG, "not an HLS playlist (${stream.label}): " +
                    text.take(160).replace(Regex("\\s+"), " "))
                return emptyList()
            }
            if (!text.contains("#EXT-X-STREAM-INF")) {
                if (stream.height > 0) return single
                val h = PerverZijaXsftk.heightFromPlayable(stream.url)
                return if (h > 0) listOf(stream.copy(label = "${h}p", height = h)) else single
            }
            val base = if (isDataUri(stream.url)) null else URI(stream.url)
            val lines = text.lines()
            val variants = mutableListOf<PerverZijaStream>()
            lines.forEachIndexed { i, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
                val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    ?.trim() ?: return@forEachIndexed
                var height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                if (height == 0) height = PerverZijaXsftk.heightFromPlayable(resolveVariant(base, uri))
                val kbps = (BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L) / 1000
                val tag = if (height > 0) "${height}p" else if (kbps > 0) "${kbps}k" else "auto"
                variants += PerverZijaStream(
                    label = tag,
                    url = resolveVariant(base, uri),
                    referer = stream.referer,
                    height = height,
                )
            }
            if (variants.isEmpty()) return single
            variants.distinctBy { it.label }.sortedByDescending { it.height } +
                stream.copy(label = "Auto")
        }.onFailure { Log.w(TAG, "expandHls failed, using master", it) }.getOrDefault(single)
    }

    private fun resolveVariant(base: URI?, uri: String): String {
        if (isDataUri(uri) || uri.startsWith("http://", true) || uri.startsWith("https://", true)) return uri
        if (uri.startsWith("//")) return "https:$uri"
        return base?.resolve(uri)?.toString() ?: uri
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

    companion object {
        private const val TAG = "PerverZijaResolver"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): PerverZijaStreamResolver = SiteObjectsEntryPoint.get(applicationContext).perverZijaStreamResolver()
    }
}
