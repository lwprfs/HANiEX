package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import android.util.Base64
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model.BestBondageVideosSource
import com.yenaly.han1meviewer.util.logHost
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import dagger.Lazy

/**
 * Turns the page's player embed into playable streams.
 *
 * The site embeds a VOE player. VOE answers with a tiny redirect page and then with a player page
 * that carries the stream inside an obfuscated JSON blob. The HLS segments are only served with the
 * Referer/Origin of that final player page, so the origin of the page we land on is returned as the
 * source referer. Embeds that are not VOE fall back to scanning for direct media links.
 */
@Singleton
class BestBondageVideosStreamResolver @Inject constructor(
    private val bestBondageVideosNetwork: Lazy<BestBondageVideosNetwork>,
) {

    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp4|m3u8)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val JS_REDIRECT_REGEX = Regex("""window\.location\.href\s*=\s*['"](https?://[^'"]+)['"]""")
    private val VOE_BLOB_REGEX = Regex(
        """<script[^>]*type=["']application/json["'][^>]*>\s*\[?\s*"([^"]+)"\s*\]?\s*</script>"""
    )
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")
    private val HEIGHT_REGEX = Regex("""(\d{3,4})\s*p""", RegexOption.IGNORE_CASE)

    private val IGNORED_HOSTS = listOf(
        "magsrv.com", "realsrv.com", "pemsrv.com", "exoclick", "juicyads", "trafficjunky",
        "doubleclick", "openrtb-banner", "pncloudfl",
    )

    fun resolve(embeds: List<String>, pageUrl: String): List<BestBondageVideosSource> {
        for (embed in embeds.take(MAX_EMBEDS)) {
            val sources = runCatching { resolveOne(embed, pageUrl) }
                .onFailure { Log.w(TAG, "resolve failed for ${embed.logHost()}", it) }
                .getOrDefault(emptyList())
            if (sources.isNotEmpty()) return sources
        }
        return emptyList()
    }

    private class Page(val html: String, val finalUrl: String)

    private fun fetch(url: String, referer: String, origin: String? = null): Page? {
        val request = Request.Builder()
            .url(url)
            .header("Referer", referer)
            .apply { origin?.let { header("Origin", it) } }
            .header("Accept", "text/html,application/xhtml+xml,application/vnd.apple.mpegurl,*/*;q=0.8")
            .build()
        return bestBondageVideosNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "HTTP ${resp.code} for ${url.logHost()}")
                return null
            }
            Page(resp.body.string().orEmpty(), resp.request.url.toString())
        }
    }

    private fun originOf(url: String): String =
        runCatching {
            val u = java.net.URI(url)
            "${u.scheme}://${u.host}/"
        }.getOrDefault(url)

    private fun resolveOne(embedUrl: String, pageUrl: String): List<BestBondageVideosSource> {
        val host = runCatching { java.net.URI(embedUrl).host }.getOrNull().orEmpty().lowercase()
        if (host.contains("voe")) voe(embedUrl, pageUrl).takeIf { it.isNotEmpty() }?.let { return it }
        return generic(embedUrl, pageUrl)
    }

    // VOE

    private fun voe(embedUrl: String, pageUrl: String): List<BestBondageVideosSource> {
        var page = fetch(embedUrl.substringBefore('#'), pageUrl, originOf(pageUrl).trimEnd('/'))
            ?: return emptyList()
        repeat(2) {
            if (page.html.length < 2_000 && page.html.contains("window.location.href")) {
                val next = JS_REDIRECT_REGEX.find(page.html)?.groupValues?.get(1) ?: return@repeat
                page = fetch(next, originOf(embedUrl), null) ?: return emptyList()
            }
        }
        val stream = voeStreamFrom(page.html) ?: return emptyList()
        val referer = originOf(page.finalUrl)
        return expandHls(BestBondageVideosSource(label = "Default", url = stream, height = 0, referer = referer))
    }

    private fun decodeIfBase64(value: String): String? =
        if (value.startsWith("http")) value
        else runCatching { String(Base64.decode(value, Base64.DEFAULT)) }.getOrNull()?.takeIf { it.startsWith("http") }

    private fun voeStreamFrom(html: String): String? {
        for (key in listOf("hls", "mp4")) {
            Regex("""['"]$key['"]\s*:\s*['"]([^'"]+)['"]""").find(html)?.groupValues?.get(1)
                ?.let(::decodeIfBase64)?.let { return it }
        }
        val blob = VOE_BLOB_REGEX.find(html)?.groupValues?.get(1) ?: return null
        val json = runCatching { decodeVoeBlob(blob) }.getOrNull() ?: return null
        for (key in listOf("source", "direct_access_url", "hls", "mp4")) {
            val v = json.optString(key)
            if (v.startsWith("http")) return v
        }
        return null
    }

    private fun decodeVoeBlob(encoded: String): JSONObject {
        var s = encoded.map { c ->
            when (c) {
                in 'a'..'z' -> 'a' + (c - 'a' + 13) % 26
                in 'A'..'Z' -> 'A' + (c - 'A' + 13) % 26
                else -> c
            }
        }.joinToString("")
        for (pattern in listOf("@$", "^^", "~@", "%?", "*~", "!!", "#&")) s = s.replace(pattern, "")
        s = String(Base64.decode(s, Base64.DEFAULT))
        s = s.map { (it.code - 3).toChar() }.joinToString("").reversed()
        s = String(Base64.decode(s, Base64.DEFAULT))
        return JSONObject(s)
    }

    /** Splits an HLS master playlist into one source per quality, best first, plus an Auto entry. */
    private fun expandHls(master: BestBondageVideosSource): List<BestBondageVideosSource> {
        val single = listOf(master)
        if (!master.url.substringBefore('?').contains(".m3u8", ignoreCase = true)) return single
        return runCatching {
            val text = fetch(master.url, master.referer, master.referer.trimEnd('/'))?.html
                ?: return single
            if (!text.contains("#EXT-X-STREAM-INF")) return single
            val base = java.net.URI(master.url)
            val lines = text.lines()
            val variants = mutableListOf<BestBondageVideosSource>()
            lines.forEachIndexed { i, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
                val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    ?.trim() ?: return@forEachIndexed
                val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                val kbps = (BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L) / 1000
                val tag = when {
                    height > 0 -> "${height}p"
                    kbps > 0 -> "${kbps}k"
                    else -> "Auto"
                }
                variants += BestBondageVideosSource(
                    label = tag,
                    url = base.resolve(uri).toString(),
                    height = height,
                    referer = master.referer,
                )
            }
            if (variants.isEmpty()) return single
            val unique = variants.distinctBy { it.label }.sortedByDescending { it.height }
            if (unique.size == 1) single else unique + master.copy(label = "Auto")
        }.onFailure { Log.w(TAG, "expandHls failed, using master", it) }.getOrDefault(single)
    }

    // Generic embed

    private fun generic(embedUrl: String, pageUrl: String): List<BestBondageVideosSource> {
        val page = fetch(embedUrl, pageUrl) ?: return emptyList()
        if (page.html.isBlank()) return emptyList()
        val normalized = page.html.replace("\\/", "/").replace("&amp;", "&")
        val doc = Jsoup.parse(normalized, embedUrl)

        val urls = LinkedHashSet<String>()
        doc.select("video source[src], video[src]").forEach { el ->
            el.absUrl("src").takeIf { it.startsWith("http") }?.let(urls::add)
        }
        MEDIA_REGEX.findAll(normalized).forEach { urls.add(it.value) }

        val referer = originOf(page.finalUrl)
        val usable = urls.filter { url ->
            val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
            IGNORED_HOSTS.none { host.contains(it) }
        }
        return usable.mapIndexed { index, url ->
            val height = HEIGHT_REGEX.find(url.substringBefore('?').substringAfterLast('/'))
                ?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val label = when {
                height > 0 -> "${height}p"
                usable.size == 1 -> "Default"
                else -> "Source ${index + 1}"
            }
            BestBondageVideosSource(label = label, url = url, height = height, referer = referer)
        }.distinctBy { it.label }.sortedByDescending { it.height }
    }

    companion object {
        private const val TAG = "BestBondageVideosResolver"
        private const val MAX_EMBEDS = 3
    }
}
