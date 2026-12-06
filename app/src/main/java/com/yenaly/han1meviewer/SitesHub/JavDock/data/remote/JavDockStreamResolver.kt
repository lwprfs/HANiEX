package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import android.util.Base64
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockDetail
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/**
 * javdock stream flow:
 * 1. `data-ts-live` of `#player-wrapper` is decoded into a `sources` token.
 * 2. `POST /api/play/` returns the player URL (`data`) and fallback servers (`reserve`),
 *    both encoded with [JavDockPlayerCodec].
 * 3. The player page is opened and its HLS playlist is taken from the page source or,
 *    failing that, from the traffic of a hidden WebView ([JavDockWebSniffer]).
 */
object JavDockStreamResolver {

    private const val TAG = "JavDockResolver"

    private val M3U8_REGEX = Regex(
        """https?:(?:\\?/){2}[^"'\s<>\\]+(?:\\?/)?[^"'\s<>]*?\.m3u8[^"'\s<>]*"""
    )
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")

    /** Player URLs for a video, best server first. */
    suspend fun playerUrls(detail: JavDockDetail): List<String> = withContext(Dispatchers.IO) {
        val info = detail.player ?: return@withContext emptyList()
        val sources = runCatching { JavDockPlayerCodec.decode(info.postId, info.live, true) }
            .onFailure { Log.e(TAG, "sources decode failed", it) }
            .getOrNull() ?: return@withContext emptyList()

        runCatching { warmUp() }

        val body = FormBody.Builder()
            .add("sources", sources)
            .add("ep", "1")
            .add("ver", "2")
            .build()
        val request = Request.Builder()
            .url("${JavDockConstants.BASE_URL}/api/play/")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .header("Origin", JavDockConstants.BASE_URL)
            .header("Referer", detail.pageUrl)
            .post(body)
            .build()
        runCatching {
            JavDockNetwork.sharedOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(resp.body.string())
                if (!json.optBoolean("status", false)) return@use emptyList<String>()
                val urls = LinkedHashSet<String>()
                json.optString("data").takeIf { it.isNotBlank() }
                    ?.let { decodeUrl(info.postId, it) }?.let(urls::add)
                json.optString("reserve").takeIf { it.isNotBlank() }?.let { reserve ->
                    runCatching {
                        val list = JSONArray(JavDockPlayerCodec.decode(info.postId, reserve, false))
                        for (i in 0 until list.length()) {
                            list.optJSONObject(i)?.optString("data")
                                ?.takeIf { it.isNotBlank() }
                                ?.let { decodeUrl(info.postId, it) }
                                ?.let(urls::add)
                        }
                    }.onFailure { Log.w(TAG, "reserve decode failed", it) }
                }
                urls.toList()
            }
        }.onFailure { Log.e(TAG, "play api failed", it) }.getOrDefault(emptyList())
    }

    suspend fun resolve(detail: JavDockDetail, playerUrl: String): List<JavDockStream> =
        withContext(Dispatchers.IO) {
            val origin = originOf(playerUrl) ?: return@withContext emptyList()
            val referer = "$origin/"

            // Some servers are dead (their playlist answers 403), so every candidate is verified
            // before it is accepted: the caller then moves on to the next server.
            val fromPage = runCatching { findAllInPage(playerUrl, JavDockConstants.BASE_URL + "/") }
                .onFailure { Log.w(TAG, "page scan failed: $playerUrl", it) }
                .getOrDefault(emptyList())
            var master: String? = null
            var masterText: String? = null
            for (candidate in fromPage) {
                val text = fetchPlaylist(candidate, referer)
                if (text != null) {
                    master = candidate
                    masterText = text
                    break
                }
                Log.w(TAG, "playlist rejected: ${candidate.substringBefore('?')}")
            }
            // Only watch the player's traffic when the page itself gave no link at all.
            if (master == null && fromPage.isEmpty()) {
                master = JavDockWebSniffer.sniff(playerUrl, JavDockConstants.BASE_URL + "/") { url ->
                    fetchPlaylist(url, referer)?.also { masterText = it } != null
                }
            }
            val found = master ?: return@withContext emptyList()
            Log.d(TAG, "playlist for ${detail.code}: ${found.substringBefore('?')}")
            expandHls(JavDockStream(found, "Auto", referer), masterText)
        }

    private fun decodeUrl(postId: String, encoded: String): String? =
        runCatching { JavDockPlayerCodec.decode(postId, encoded, false).trim() }
            .getOrNull()
            ?.let { if (it.startsWith("//")) "https:$it" else it }
            ?.takeIf { it.startsWith("http") }

    /** The site sets a marker cookie through this endpoint; failures are harmless. */
    private fun warmUp() {
        val request = Request.Builder()
            .url("${JavDockConstants.BASE_URL}/api/scribe/")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", JavDockConstants.BASE_URL + "/")
            .build()
        JavDockNetwork.sharedOkHttpClient.newCall(request).execute().close()
    }

    private val BASE64_BLOB = Regex("""["']([A-Za-z0-9+/_-]{24,}={0,2})["']""")

    /** Every HLS playlist link in the player page, in page order: plain, escaped or base64. */
    private fun findAllInPage(playerUrl: String, referer: String): List<String> {
        val request = Request.Builder().url(playerUrl).header("Referer", referer).build()
        val html = JavDockNetwork.sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body.string()
        }
        val urls = LinkedHashSet<String>()
        M3U8_REGEX.findAll(html).forEach {
            urls += it.value.replace("\\/", "/").replace("\\u0026", "&").replace("&amp;", "&")
        }
        if (urls.isEmpty()) {
            // The link may be hidden in a base64 blob (the player script calls atob on it).
            BASE64_BLOB.findAll(html).forEach { m ->
                val blob = m.groupValues[1]
                for (variant in listOf(blob, blob.reversed())) {
                    val plain = runCatching {
                        String(Base64.decode(variant, Base64.URL_SAFE or Base64.DEFAULT), Charsets.UTF_8)
                    }.getOrNull() ?: continue
                    M3U8_REGEX.find(plain)?.let {
                        urls += it.value.replace("\\/", "/").replace("&amp;", "&")
                    }
                }
            }
        }
        return urls.map { if (it.startsWith("//")) "https:$it" else it }
    }

    /** The playlist text when [url] really serves an HLS playlist, otherwise null. */
    private fun fetchPlaylist(url: String, referer: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("Referer", referer)
            .header("Origin", referer.trimEnd('/'))
            .build()
        JavDockNetwork.streamClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            resp.body.string().takeIf { it.trimStart().startsWith("#EXTM3U") }
        }
    }.onFailure { Log.w(TAG, "playlist fetch failed: ${url.substringBefore('?')}", it) }.getOrNull()

    private fun originOf(url: String): String? =
        url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }

    private fun expandHls(stream: JavDockStream, preloaded: String?): List<JavDockStream> {
        val single = listOf(stream)
        return runCatching {
            val text = preloaded ?: return single
            if (!text.contains("#EXT-X-STREAM-INF")) return single
            val base = URI(stream.url)
            val lines = text.lines()
            val variants = mutableListOf<JavDockStream>()
            lines.forEachIndexed { i, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
                val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    ?.trim() ?: return@forEachIndexed
                val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                val kbps = (BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L) / 1000
                val tag = if (height > 0) "${height}p" else if (kbps > 0) "${kbps}k" else "auto"
                variants += JavDockStream(
                    url = base.resolve(uri).toString(),
                    label = tag,
                    referer = stream.referer,
                    height = height,
                )
            }
            if (variants.isEmpty()) return single
            variants.distinctBy { it.label }.sortedByDescending { it.height } +
                stream.copy(label = "Auto")
        }.onFailure { Log.w(TAG, "expandHls failed, using master", it) }.getOrDefault(single)
    }
}
