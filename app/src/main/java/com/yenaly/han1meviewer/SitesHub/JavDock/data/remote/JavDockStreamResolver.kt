package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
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
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class JavDockStreamResolver @Inject constructor(
    private val javDockNetwork: Lazy<JavDockNetwork>,
    private val javDockWebSniffer: Lazy<JavDockWebSniffer>,
) {


    private val M3U8_REGEX = Regex(
        """https?:(?:\\?/){2}[^"'\s<>\\]+(?:\\?/)?[^"'\s<>]*?\.m3u8[^"'\s<>]*"""
    )
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")

    suspend fun playerUrls(detail: JavDockDetail): List<String> = withContext(Dispatchers.IO) {
        val info = detail.player ?: return@withContext emptyList()
        val sources = runCatching { JavDockPlayerCodec.decode(info.postId, info.live, true) }
            .onFailure { Log.e(TAG, "sources decode failed", it) }
            .getOrNull() ?: return@withContext emptyList()

        ignoreErrors { warmUp() }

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
            javDockNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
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
            var streamReferer = referer
            if (master == null && fromPage.isEmpty()) {
                val sniffed = javDockWebSniffer.get().sniff(playerUrl, JavDockConstants.BASE_URL + "/") { s ->
                    val pageReferer = s.referer?.let(::originOf)?.let { "$it/" }
                    val attempts = listOfNotNull(pageReferer, referer).distinct()
                    attempts.firstNotNullOfOrNull { ref ->
                        fetchPlaylist(s.url, ref)?.let { text -> ref to text }
                    }?.also { (ref, text) ->
                        masterText = text
                        streamReferer = ref
                    } != null
                }
                if (sniffed != null) {
                    master = sniffed.url
                    if (masterText == null) {
                        streamReferer = sniffed.referer?.let(::originOf)?.let { "$it/" } ?: referer
                    }
                }
            }
            val found = master ?: return@withContext emptyList()
            Log.d(TAG, "playlist for ${detail.code}: ${found.substringBefore('?')}")
            expandHls(JavDockStream(found, "Auto", streamReferer), masterText)
        }

    private fun decodeUrl(postId: String, encoded: String): String? =
        runCatching { JavDockPlayerCodec.decode(postId, encoded, false).trim() }
            .getOrNull()
            ?.let { if (it.startsWith("//")) "https:$it" else it }
            ?.takeIf { it.startsWith("http") }

    private fun warmUp() {
        val request = Request.Builder()
            .url("${JavDockConstants.BASE_URL}/api/scribe/")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", JavDockConstants.BASE_URL + "/")
            .build()
        javDockNetwork.get().sharedOkHttpClient.newCall(request).execute().close()
    }

    private val BASE64_BLOB = Regex("""["']([A-Za-z0-9+/_-]{24,}={0,2})["']""")

    private fun findAllInPage(playerUrl: String, referer: String): List<String> {
        val request = Request.Builder().url(playerUrl).header("Referer", referer).build()
        val html = javDockNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body.string()
        }
        val urls = LinkedHashSet<String>()
        M3U8_REGEX.findAll(html).forEach {
            urls += it.value.replace("\\/", "/").replace("\\u0026", "&").replace("&amp;", "&")
        }
        if (urls.isEmpty()) {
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

    private fun fetchPlaylist(url: String, referer: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("Referer", referer)
            .header("Origin", referer.trimEnd('/'))
            .build()
        javDockNetwork.get().streamClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "playlist HTTP ${resp.code}: ${url.substringBefore('?')} (referer=$referer)")
                return@use null
            }
            resp.body.string().takeIf { it.trimStart().startsWith("#EXTM3U") }
                ?: run {
                    Log.w(TAG, "not an m3u8: ${url.substringBefore('?')}")
                    null
                }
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

    companion object {
        private const val TAG = "JavDockResolver"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): JavDockStreamResolver = SiteObjectsEntryPoint.get(applicationContext).javDockStreamResolver()
    }
}
