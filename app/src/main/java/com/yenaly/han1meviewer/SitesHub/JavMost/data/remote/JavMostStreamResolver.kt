package com.yenaly.han1meviewer.SitesHub.JavMost.data.remote

import android.util.Base64
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostSettings
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostDetail
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostServer
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Request
import org.json.JSONObject
import java.net.URI

object JavMostStreamResolver {

    private const val TAG = "JavMostResolver"

    private val STREAMTAPE_REGEX = Regex(
        """getElementById\('(?:robotlink|ideoooolink|norobotlink)'\)\.innerHTML\s*=\s*'([^']*)'\s*\+\s*\('([^']*)'\)((?:\.substring\(\d+\))*)"""
    )
    private val SUBSTRING_REGEX = Regex("""substring\((\d+)\)""")
    private val PACKED_REGEX = Regex(
        """\}\('(.*)',\s*(\d+),\s*(\d+),\s*'(.*?)'\.split\('\|'\)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val FILE_REGEX = Regex("""file\s*:\s*["'](https?:[^"']+)["']""")
    private val HLS_KEY_REGEX = Regex("""["']?hls\d*["']?\s*:\s*["'](https?:[^"']+)["']""")
    private val M3U8_REGEX = Regex("""https?:(?:\\?/){2}[^"'\s<>\\]+(?:\\?/)?[^"'\s<>]*?\.m3u8[^"'\s<>]*""")
    private val MP4_REGEX = Regex("""https?:(?:\\?/){2}[^"'\s<>]+?\.mp4[^"'\s<>]*""")
    private val IFRAME_REGEX = Regex("""<iframe[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val JS_REDIRECT_REGEX = Regex("""window\.location\.href\s*=\s*['"](https?://[^'"]+)['"]""")
    private val PASS_MD5_REGEX = Regex("""/pass_md5/[^'"\s]+""")
    private val WORD_REGEX = Regex("""\b\w+\b""")
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")

    suspend fun resolve(
        detail: JavMostDetail,
        server: JavMostServer,
    ): List<JavMostStream> = withContext(Dispatchers.IO) {
        val embeds = requestEmbedUrls(detail, server)
        if (embeds.isEmpty()) {
            Log.w(TAG, "No embed URL for ${server.name}")
            return@withContext emptyList()
        }
        val page = detail.pageUrl
        val label = server.name
        for (embed in embeds) {
            val single = runCatching { resolveEmbed(embed, label, page) }
                .onFailure { Log.e(TAG, "embed failed: $embed", it) }
                .getOrNull() ?: continue
            val streams = orderByPreference(expandHls(single))
            if (streams.isNotEmpty()) return@withContext streams
        }
        emptyList()
    }

    private fun resolveEmbed(embed: String, label: String, page: String): JavMostStream? {
        // The AJAX row may hand back the HLS stream itself rather than an embed page.
        if (isDirectHls(embed)) {
            return JavMostStream(embed, label, JavMostConstants.BASE_URL + "/")
        }
        val host = embed.toHttpUrlOrNull()?.host.orEmpty().lowercase()
        Log.d(TAG, "server=$label host=$host")
        return when {
            host.contains("emturbovid") || host.contains("turbovid") ->
                emturbovid(embed, label, page)

            host.contains("dooplayer") || host.contains("mostplayer") ->
                xEmbed(embed, label, page)

            host.contains("streamtape") || host.contains("tape") || host.contains("strtpe") ->
                streamtape(embed, label, page)

            host.contains("voe") -> voe(embed, label, page)
            host.contains("dood") || host.contains("dsvplay") || host.contains("ds2play") ||
                host.contains("d000d") || host.contains("d0000d") -> dood(embed, label, page)

            host.contains("fembed") || host.contains("femax") || host.contains("fcdn") ->
                fembed(embed, label, page)

            else -> generic(embed, label, page) ?: xEmbed(embed, label, page)
        }
    }

    /** Path-only check so a query token is not a false hit. */
    private fun isDirectHls(url: String): Boolean =
        url.substringBefore('?').substringBefore('#').lowercase().endsWith(".m3u8")

    /** {"status":"success","data":["<embed-or-stream>", ...]} -> every http url, slashes unescaped. */
    private fun requestEmbedUrls(detail: JavMostDetail, server: JavMostServer): List<String> {
        if (detail.playerValue.isBlank()) return emptyList()
        val endpoint = detail.playerEndpoint.ifBlank { JavMostConstants.DEFAULT_PLAYER_ENDPOINT }
        val body = FormBody.Builder()
            .add("group", server.group)
            .add("part", server.part)
            .add("code", server.code)
            .add("code2", server.code2)
            .add("code3", server.code3)
            .add("value", detail.playerValue)
            .add("sound", "av")
            .build()
        val request = Request.Builder()
            .url("${JavMostConstants.BASE_URL}/$endpoint/")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", JavMostConstants.BASE_URL)
            .header("Referer", detail.pageUrl)
            .post(body)
            .build()
        return runCatching {
            JavMostNetwork.sharedOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val text = resp.body.string()
                val json = JSONObject(text)
                if (json.optString("status") != "success") return@use emptyList<String>()
                val data = json.optJSONArray("data") ?: return@use emptyList<String>()
                (0 until data.length()).map { data.optString(it).replace("\\/", "/") }
                    .filter { it.startsWith("http") }
                    .distinct()
            }
        }.onFailure { Log.e(TAG, "player endpoint failed", it) }.getOrDefault(emptyList())
    }

    private data class Fetched(val body: String, val finalUrl: String)

    private fun fetchFull(
        url: String,
        referer: String,
        origin: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): Fetched {
        val builder = Request.Builder().url(url).header("Referer", referer)
        if (origin != null) builder.header("Origin", origin)
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        return JavMostNetwork.sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            Fetched(resp.body.string(), resp.request.url.toString())
        }
    }

    private fun fetch(
        url: String,
        referer: String,
        origin: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): String = fetchFull(url, referer, origin, extraHeaders).body

    private fun originOf(url: String): String? =
        url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }

    private fun unescape(url: String): String = url.replace("\\/", "/").replace("\\u0026", "&")

    private val URL_PLAY_REGEX = Regex("""urlPlay\s*=\s*['"]([^'"]+m3u8[^'"]*)['"]""")
    private val DATA_HASH_REGEX = Regex("""data-hash="([^"]+m3u8[^"]*)"""")
    private val X_EMBED_REGEX = Regex("""content="?([^">\s]+)"?\s*name=x-embed-(\w+)""")
    private val JSON_URL_REGEX = Regex(""""url"\s*:\s*"([^"]+)"""")

    /** emturbovid.com/t/<id> -> turbovidhls.com/t/<id>; m3u8 sits in urlPlay / data-hash. */
    private fun emturbovid(embedUrl: String, label: String, page: String): JavMostStream? = runCatching {
        val html = fetch(embedUrl.substringBefore('#'), page)
        val m3u8 = (URL_PLAY_REGEX.find(html)?.groupValues?.get(1)
            ?: DATA_HASH_REGEX.find(html)?.groupValues?.get(1))
            ?.let(::unescape) ?: return null
        JavMostStream(m3u8, label, JavMostConstants.BASE_URL + "/")
    }.onFailure { Log.e(TAG, "emturbovid failed", it) }.getOrNull()

    /**
     * dooplayer/mostplayer "x-embed" contract, host-agnostic (detected by its metas).
     * The embed page returns 204 without Sec-Fetch-Dest: iframe + Referer. Metas
     * token/api/et/sig -> POST <api><urlencoded token> with X-Embed-* headers and
     * {"ref": <embed>} -> {"ok":true,"url":"<stream>"}.
     */
    private fun xEmbed(embedUrl: String, label: String, page: String): JavMostStream? = runCatching {
        val clean = embedUrl.substringBefore('#')
        val html = fetch(clean, page, extraHeaders = mapOf("Sec-Fetch-Dest" to "iframe"))
        val metas = X_EMBED_REGEX.findAll(html).associate { it.groupValues[2] to it.groupValues[1] }
        val token = metas["token"]?.takeIf { it.isNotBlank() } ?: return null
        val api = metas["api"]?.takeIf { it.startsWith("http") } ?: return null
        val et = metas["et"]?.takeIf { it.isNotBlank() } ?: return null
        val sig = metas["sig"]?.takeIf { it.isNotBlank() } ?: return null
        val request = Request.Builder()
            .url(api + java.net.URLEncoder.encode(token, "utf-8"))
            .header("Referer", clean)
            .header("X-Embed-Auth", "1")
            .header("X-Embed-ET", et)
            .header("X-Embed-SIG", sig)
            .post(
                JSONObject().put("ref", clean).toString()
                    .toRequestBody("application/json".toMediaType())
            )
            .build()
        val body = JavMostNetwork.sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body.string()
        }
        if (!body.trimStart().startsWith("{") || !body.contains("\"ok\":true")) return null
        val stream = JSON_URL_REGEX.find(body)?.groupValues?.get(1)?.let(::unescape)
            ?.takeIf { it.startsWith("http") } ?: return null
        JavMostStream(stream, label, clean)
    }.onFailure { Log.e(TAG, "x-embed failed", it) }.getOrNull()

    private fun streamtape(embedUrl: String, label: String, page: String): JavMostStream? = runCatching {
        val clean = embedUrl.substringBefore('#')
        val html = fetch(clean, page)
        val match = STREAMTAPE_REGEX.findAll(html).lastOrNull() ?: return null
        val (prefix, inner, subs) = match.destructured
        var tail = inner
        SUBSTRING_REGEX.findAll(subs).forEach { n -> tail = tail.drop(n.groupValues[1].toInt()) }
        val path = prefix + tail
        val origin = originOf(clean) ?: "https://streamtape.com"
        val url = when {
            path.startsWith("//") -> "https:$path"
            path.startsWith("http") -> path
            else -> "$origin/${path.trimStart('/')}"
        }
        JavMostStream(url, label, "$origin/")
    }.onFailure { Log.e(TAG, "streamtape failed", it) }.getOrNull()

    private fun voe(embedUrl: String, label: String, page: String): JavMostStream? = runCatching {
        var pageUrl = embedUrl.substringBefore('#')
        var html = fetch(pageUrl, page)
        repeat(2) {
            if (html.length < 2_000 && html.contains("window.location.href")) {
                val next = JS_REDIRECT_REGEX.find(html)?.groupValues?.get(1) ?: return@repeat
                pageUrl = next
                html = fetch(pageUrl, page)
            }
        }
        val origin = originOf(pageUrl) ?: return null
        val url = voeStreamFrom(html) ?: return null
        JavMostStream(url, label, "$origin/")
    }.onFailure { Log.e(TAG, "voe failed", it) }.getOrNull()

    private fun voeStreamFrom(html: String): String? {
        for (key in listOf("hls", "mp4")) {
            Regex("""['"]$key['"]\s*:\s*['"]([^'"]+)['"]""").find(html)?.groupValues?.get(1)?.let { v ->
                val decoded = if (v.startsWith("http")) v else runCatching {
                    String(Base64.decode(v, Base64.DEFAULT))
                }.getOrNull()
                if (decoded?.startsWith("http") == true) return decoded
            }
        }
        val blob = Regex("""<script[^>]*type=["']application/json["'][^>]*>\s*\[?\s*"([^"]+)"\s*\]?\s*</script>""")
            .find(html)?.groupValues?.get(1)
        if (blob != null) {
            val json = runCatching { decodeVoeBlob(blob) }.getOrNull()
            if (json != null) {
                for (key in listOf("source", "direct_access_url", "hls", "mp4")) {
                    val v = json.optString(key)
                    if (v.startsWith("http")) return v
                }
            }
        }
        return null
    }

    private fun decodeVoeBlob(encoded: String): JSONObject {
        val rot13 = encoded.map { c ->
            when (c) {
                in 'a'..'z' -> 'a' + (c - 'a' + 13) % 26
                in 'A'..'Z' -> 'A' + (c - 'A' + 13) % 26
                else -> c
            }
        }.joinToString("")
        var s = rot13
        for (pattern in listOf("@$", "^^", "~@", "%?", "*~", "!!", "#&")) s = s.replace(pattern, "")
        s = String(Base64.decode(s, Base64.DEFAULT))
        s = s.map { (it.code - 3).toChar() }.joinToString("").reversed()
        s = String(Base64.decode(s, Base64.DEFAULT))
        return JSONObject(s)
    }

    private fun dood(embedUrl: String, label: String, page: String): JavMostStream? = runCatching {
        val embed = embedUrl.substringBefore('#').replace("/d/", "/e/")
        val first = fetchFull(embed, page)
        val origin = originOf(first.finalUrl) ?: return null
        val pass = PASS_MD5_REGEX.find(first.body)?.value ?: return null
        val token = pass.substringAfterLast('/')
        val base = fetch("$origin$pass", first.finalUrl).trim()
        if (!base.startsWith("http")) return null
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val random = (1..10).map { alphabet.random() }.joinToString("")
        JavMostStream(
            url = "$base$random?token=$token&expiry=${System.currentTimeMillis()}",
            label = label,
            referer = "$origin/",
        )
    }.onFailure { Log.e(TAG, "dood failed", it) }.getOrNull()

    private fun fembed(embedUrl: String, label: String, page: String): JavMostStream? = runCatching {
        val clean = embedUrl.substringBefore('#').substringBefore('?')
        val origin = originOf(clean) ?: return null
        val id = clean.trimEnd('/').substringAfterLast('/')
        val request = Request.Builder()
            .url("$origin/api/source/$id")
            .header("Referer", clean)
            .header("Origin", origin)
            .post(FormBody.Builder().add("r", page).add("d", clean.toHttpUrlOrNull()?.host.orEmpty()).build())
            .build()
        val json = JavMostNetwork.sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            JSONObject(resp.body.string())
        }
        val data = json.optJSONArray("data") ?: return null
        var best: JavMostStream? = null
        for (i in 0 until data.length()) {
            val o = data.optJSONObject(i) ?: continue
            val file = o.optString("file").takeIf { it.startsWith("http") } ?: continue
            val q = o.optString("label")
            val h = q.removeSuffix("p").toIntOrNull() ?: 0
            if (best == null || h > best.height) best = JavMostStream(file, "$label - $q", "$origin/", h)
        }
        best
    }.onFailure { Log.e(TAG, "fembed failed", it) }.getOrNull()

    private fun generic(embedUrl: String, label: String, page: String, depth: Int = 0): JavMostStream? =
        runCatching {
            val clean = embedUrl.substringBefore('#')
            val origin = originOf(clean) ?: return null
            val html = fetch(clean, page)
            val script = unpack(html) ?: html
            val url = (FILE_REGEX.find(script)?.groupValues?.get(1)
                ?: HLS_KEY_REGEX.find(script)?.groupValues?.get(1)
                ?: M3U8_REGEX.find(script)?.value
                ?: MP4_REGEX.find(script)?.value)
                ?.let(::unescape)
            if (url != null) return JavMostStream(url, label, "$origin/")
            if (depth < 1) {
                val iframe = IFRAME_REGEX.find(html)?.groupValues?.get(1)
                if (iframe != null) {
                    val abs = URI(clean).resolve(iframe).toString()
                    return generic(abs, label, clean, depth + 1)
                }
            }
            null
        }.onFailure { Log.e(TAG, "generic failed", it) }.getOrNull()

    private fun expandHls(stream: JavMostStream): List<JavMostStream> {
        val single = listOf(stream)
        if (!stream.url.substringBefore('?').contains(".m3u8", ignoreCase = true)) return single
        return runCatching {
            val text = fetch(stream.url, stream.referer, stream.referer.trimEnd('/'))
            if (!text.contains("#EXT-X-STREAM-INF")) return single
            val base = URI(stream.url)
            val lines = text.lines()
            val variants = mutableListOf<JavMostStream>()
            lines.forEachIndexed { i, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
                val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    ?.trim() ?: return@forEachIndexed
                val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                val kbps = (BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L) / 1000
                val tag = if (height > 0) "${height}p" else if (kbps > 0) "${kbps}k" else "auto"
                variants += JavMostStream(
                    url = base.resolve(uri).toString(),
                    label = "${stream.label} - $tag",
                    referer = stream.referer,
                    height = height,
                )
            }
            if (variants.isEmpty()) return single
            val unique = variants.distinctBy { it.label }.sortedByDescending { it.height }
            unique + stream.copy(label = "${stream.label} - Auto")
        }.onFailure { Log.w(TAG, "expandHls failed, using master", it) }.getOrDefault(single)
    }

    private fun orderByPreference(streams: List<JavMostStream>): List<JavMostStream> {
        if (streams.size < 2) return streams
        val target = JavMostSettings.preferredQuality.removeSuffix("p").toIntOrNull() ?: return streams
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
}
