package com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.util.logHost

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsSource
import dagger.Lazy
import kotlinx.coroutines.runBlocking
import okhttp3.Request

/**
 * Resolves `https://nowplay.to/emb{code}` (XFileSharing-style JW Player 8 embed).
 *
 * VERIFIED in the HARs: the HLS master is
 * `https://<node>.nowplay.to/hls2/01/00000/{code}_n/master.m3u8?t=..&s=..&e=43200&v=..&i=0.0&sp=0`
 * (signed query, 12 h), and playlist/segment requests carry `Referer: https://nowplay.to/` plus
 * `Origin: https://nowplay.to`.
 * UNKNOWN: the embed HTML itself was never captured (status 0). So the url is looked for in this
 * order: plain regex on the HTML, p.a.c.k.e.r unpacked script, then a hidden WebView that only
 * records the first `.m3u8` request ([CamCapsWebSniffer]).
 */
@Singleton
class CamCapsStreamResolver @Inject constructor(
    private val camCapsNetwork: Lazy<CamCapsNetwork>,
    private val camCapsWebSniffer: Lazy<CamCapsWebSniffer>,
) {

    private val PACKED_REGEX = Regex(
        """\}\('(.*)',\s*(\d+),\s*(\d+),\s*'(.*?)'\.split\('\|'\)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val WORD_REGEX = Regex("""\b\w+\b""")
    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:m3u8|mp4)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val FILE_REGEX = Regex("""(?:file|src|source)\s*[:=]\s*["']([^"']+\.(?:m3u8|mp4)[^"']*)["']""")
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")

    /** Ad / tracker hosts the resolver must never pick (report section 7). */
    private val IGNORED_HOSTS = listOf(
        "a-ads.com", "driverhugoverblown.com", "yamaexchange.com", "acscdn.com", "raw-name.pro",
        "dtscout.com", "dtscdn.com", "attentivedetail.com", "usrpubtrck.com", "ozlinedsp.com",
        "cloudflareinsights.com", "histats.com", "seenfil.com", "mrktmtrcs.net", "newshinyd.com",
        "yetansd.com", "onaudience.com", "crwdcntrl.net", "sunrosehippi.com", "tookbysacki.cyou",
        "wheneeremparlveiny.cfd", "vinnyvower.cfd", "adsco.re", "intellipopup.com",
        "inadsexchange.com", "refpa-78460.com", "jwpltx.com", "doubleclick", "exoclick",
        "juicyads", "trafficjunky", "googlesyndication.com",
    )

    fun resolve(embeds: List<String>, pageUrl: String): List<CamCapsSource> {
        for (embed in embeds.take(MAX_EMBEDS)) {
            val sources = runCatching { resolveOne(embed, pageUrl) }
                .onFailure { Log.w(TAG, "resolve failed for ${embed.logHost()}", it) }
                .getOrDefault(emptyList())
            if (sources.isNotEmpty()) return sources
        }
        return emptyList()
    }

    private fun isIgnored(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
        return IGNORED_HOSTS.any { host.contains(it) }
    }

    private fun originOf(url: String): String? =
        runCatching { java.net.URI(url) }.getOrNull()?.let { u ->
            if (u.scheme == null || u.host == null) null else "${u.scheme}://${u.host}"
        }

    private fun fetch(url: String, referer: String, origin: String? = null): String? {
        val builder = Request.Builder().url(url)
            .header("Referer", referer)
            .header("Accept", "text/html,application/xhtml+xml,application/vnd.apple.mpegurl,*/*;q=0.8")
        if (origin != null) builder.header("Origin", origin)
        return runCatching {
            camCapsNetwork.get().sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for ${url.logHost()}")
                    null
                } else {
                    resp.body.string()
                }
            }
        }.onFailure { Log.w(TAG, "fetch failed for ${url.logHost()}", it) }.getOrNull()
    }

    private fun findUrls(html: String): List<String> {
        val text = html.replace("\\/", "/").replace("&amp;", "&").replace("\\u0026", "&")
        val scripts = listOfNotNull(text, unpack(text))
        val found = LinkedHashSet<String>()
        for (script in scripts) {
            FILE_REGEX.findAll(script).forEach { found.add(it.groupValues[1]) }
            MEDIA_REGEX.findAll(script).forEach { found.add(it.value) }
        }
        return found.filter { it.startsWith("http") && !isIgnored(it) }
    }

    private fun resolveOne(embedUrl: String, pageUrl: String): List<CamCapsSource> {
        val pageOrigin = originOf(pageUrl)
        val html = fetch(embedUrl, pageUrl, pageOrigin).orEmpty()
        var url = findUrls(html).firstOrNull { it.contains(".m3u8", ignoreCase = true) }
            ?: findUrls(html).firstOrNull()
        var referer = CamCapsConstants.STREAM_REFERER

        if (url == null) {
            // Embed HTML not readable over HTTP: record the first playlist request of a hidden player.
            val sniffed = runBlocking {
                camCapsWebSniffer.get().sniff(embedUrl, pageUrl) { s ->
                    !isIgnored(s.url) && fetch(s.url, CamCapsConstants.STREAM_REFERER, "https://${CamCapsConstants.EMBED_HOST}") != null
                }
            }
            if (sniffed != null && !isIgnored(sniffed.url)) {
                url = sniffed.url
                referer = sniffed.referer?.let(::originOf)?.let { "$it/" } ?: referer
            }
        }
        val master = url ?: return emptyList()
        return expandHls(master, referer)
    }

    /** Master -> one source per variant (+ `Auto` master). A non-master or unreadable url stays single. */
    private fun expandHls(master: String, referer: String): List<CamCapsSource> {
        val single = listOf(CamCapsSource("Auto", master, 0, referer))
        if (!master.substringBefore('?').contains(".m3u8", ignoreCase = true)) return single
        val text = fetch(master, referer, referer.trimEnd('/')) ?: return single
        if (!text.contains("#EXT-X-STREAM-INF")) return single
        val base = java.net.URI(master)
        val lines = text.lines()
        val variants = mutableListOf<CamCapsSource>()
        lines.forEachIndexed { i, line ->
            if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
            val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }?.trim()
                ?: return@forEachIndexed
            val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
            variants += CamCapsSource(
                label = if (height > 0) "${height}p" else "Variant ${variants.size + 1}",
                url = base.resolve(uri).toString(),
                height = height,
                referer = referer,
            )
        }
        if (variants.isEmpty()) return single
        return variants.distinctBy { it.label }.sortedByDescending { it.height } + single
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
        private const val TAG = "CamCapsResolver"
        private const val MAX_EMBEDS = 3
    }
}
