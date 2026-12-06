package com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote

import android.util.Base64
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruSettings
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruDetail
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruServer
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URI

/**
 * jav.guru embeds every "STREAM xx" button as `https://jav.guru/searcho/?<c>d=<token>`.
 * Requesting `?<c>r=<token reversed>` (with the iframe as Referer) answers with a redirect whose
 * `Location` is the real host (streamwish family, streamtape, dood, mixdrop, maxstream, emturbovid,
 * ...). That host page is then scraped for the playable URL.
 */
object JavGuruStreamResolver {

    private const val TAG = "JavGuruResolver"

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
    private val HLS_REL_REGEX = Regex("""["']?hls\d*["']?\s*:\s*["'](/[^"']+)["']""")
    private val M3U8_REGEX = Regex("""https?:(?:\\?/){2}[^"'\s<>\\]+(?:\\?/)?[^"'\s<>]*?\.m3u8[^"'\s<>]*""")
    private val MP4_REGEX = Regex("""https?:(?:\\?/){2}[^"'\s<>]+?\.mp4[^"'\s<>]*""")
    private val URL_PLAY_REGEX = Regex("""urlPlay\s*=\s*['"]([^'"]+)['"]""")
    private val DATA_HASH_REGEX = Regex("""data-hash="([^"]+m3u8[^"]*)"""")
    private val MD_WURL_REGEX = Regex("""wurl\s*=\s*["']([^"']+)["']""")
    private val JS_REDIRECT_REGEX = Regex("""window\.location\.href\s*=\s*['"](https?://[^'"]+)['"]""")
    private val PASS_MD5_REGEX = Regex("""/pass_md5/[^'"\s]+""")
    private val CID_REGEX = Regex("""cid:\s*['"]([^'"]+)['"]""")
    private val BASE_REGEX = Regex("""base:\s*['"]([^'"]+)['"]""")
    private val RTYPE_REGEX = Regex("""rtype:\s*['"]([^'"]+)['"]""")
    private val KEYS_REGEX = Regex("""keys:\s*\[([^\]]+)]""")
    private val WORD_REGEX = Regex("""\b\w+\b""")
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")

    private val siteReferer: String get() = JavGuruConstants.BASE_URL + "/"

    suspend fun resolve(detail: JavGuruDetail, server: JavGuruServer): List<JavGuruStream> =
        withContext(Dispatchers.IO) {
            val hosterUrl = resolveHosterUrl(server.iframeUrl, detail.pageUrl)
            if (hosterUrl == null) {
                Log.w(TAG, "No hoster URL for server ${server.name}")
                return@withContext emptyList()
            }
            val host = hosterUrl.toHttpUrlOrNull()?.host.orEmpty().lowercase()
            Log.d(TAG, "server=${server.name} host=$host")
            val label = server.name
            val single = runCatching { resolveHoster(hosterUrl, host, label) }
                .onFailure { Log.e(TAG, "hoster failed: $host", it) }
                .getOrNull() ?: return@withContext emptyList()
            orderByPreference(expandHls(single))
        }

    // ------------------------------------------------------- iframe -> hoster

    private fun resolveHosterUrl(iframeUrl: String, pageUrl: String): String? {
        val parsed = iframeUrl.toHttpUrlOrNull() ?: return null
        val ownHost = JavGuruConstants.BASE_URL.toHttpUrlOrNull()?.host

        fun accept(location: String?, from: String): String? {
            if (location.isNullOrBlank()) return null
            val abs = from.toHttpUrlOrNull()?.resolve(location)?.toString() ?: return null
            val host = abs.toHttpUrlOrNull()?.host ?: return null
            return abs.takeUnless { host == ownHost }
        }

        // 1) `?<c>d=<token>`  ->  `?<c>r=<reversed token>`
        val tokenParam = parsed.queryParameterNames.firstOrNull { it.length == 2 && it[1] == 'd' }
        val token = tokenParam?.let { parsed.queryParameter(it) }.orEmpty()
        if (tokenParam != null && token.isNotBlank()) {
            val url = "${iframeUrl.substringBefore('?')}?${tokenParam[0]}r=${token.reversed()}"
            accept(redirectLocation(url, iframeUrl), url)?.let { return it }
        }

        // 2) the iframe page carries a `cfg` script describing how to build the request
        return runCatching {
            val html = fetch(iframeUrl, pageUrl)
            val doc = Jsoup.parse(html, iframeUrl)
            val script = doc.select("script").map { it.data() }.firstOrNull { "cfg" in it && "cid" in it }
                ?: return null
            val cid = CID_REGEX.find(script)?.groupValues?.get(1) ?: return null
            val rawBase = BASE_REGEX.find(script)?.groupValues?.get(1) ?: return null
            val base = parsed.resolve(rawBase)?.toString() ?: rawBase
            val rtype = RTYPE_REGEX.find(script)?.groupValues?.get(1) ?: "x"
            val keys = KEYS_REGEX.find(script)?.groupValues?.get(1)
                ?.split(",")
                ?.map { it.trim().removeSurrounding("'").removeSurrounding("\"") }
                ?: return null
            val element = doc.getElementById(cid) ?: return null
            val fullToken = keys.joinToString("") { element.attr(it) }
            if (fullToken.isBlank()) return null
            val url = "$base?${rtype}r=${fullToken.reversed()}"
            accept(redirectLocation(url, iframeUrl), url)
        }.onFailure { Log.e(TAG, "cfg scrape failed", it) }.getOrNull()
    }

    private fun redirectLocation(url: String, referer: String): String? = runCatching {
        val request = Request.Builder().url(url).header("Referer", referer).build()
        JavGuruNetwork.noRedirectClient.newCall(request).execute().use { it.header("location") }
    }.onFailure { Log.w(TAG, "redirect lookup failed", it) }.getOrNull()

    // ---------------------------------------------------------------- hosters

    private fun resolveHoster(url: String, host: String, label: String): JavGuruStream? = when {
        host.contains("streamtape") || host.contains("strtpe") || host.contains("tape") ->
            streamtape(url, label)

        host.contains("dood") || host.contains("ds2play") || host.contains("dsvplay") ||
            host.contains("d000d") || host.contains("d0000d") -> dood(url, label)

        host.contains("mixdrop") || host.contains("mixdroop") || host.contains("mxcontent") ->
            mixdrop(url, label)

        host.contains("maxstream") -> maxstream(url, label)
        host.contains("emturbovid") || host.contains("turbovid") -> emturbovid(url, label)
        host.contains("voe") -> voe(url, label)

        // javplaya / javclan / streamwish / wishembed ... and anything else with a packed player
        else -> generic(url, label, siteReferer, JavGuruConstants.BASE_URL + "/")
    }

    private data class Fetched(val body: String, val finalUrl: String)

    private fun fetchFull(url: String, referer: String, origin: String? = null): Fetched {
        val builder = Request.Builder().url(url).header("Referer", referer)
        if (origin != null) builder.header("Origin", origin)
        return JavGuruNetwork.sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            Fetched(resp.body.string(), resp.request.url.toString())
        }
    }

    private fun fetch(url: String, referer: String, origin: String? = null): String =
        fetchFull(url, referer, origin).body

    private fun originOf(url: String): String? =
        url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }

    private fun unescape(url: String): String = url.replace("\\/", "/").replace("\\u0026", "&")

    private fun generic(
        embedUrl: String,
        label: String,
        pageReferer: String,
        streamReferer: String,
    ): JavGuruStream? {
        val clean = embedUrl.substringBefore('#')
        val origin = originOf(clean) ?: return null
        val html = fetch(clean, pageReferer)
        val script = unpack(html) ?: html
        val url = (FILE_REGEX.find(script)?.groupValues?.get(1)
            ?: HLS_KEY_REGEX.find(script)?.groupValues?.get(1)
            ?: HLS_REL_REGEX.find(script)?.groupValues?.get(1)?.let { origin + it }
            ?: M3U8_REGEX.find(script)?.value
            ?: MP4_REGEX.find(script)?.value)
            ?.let(::unescape) ?: return null
        return JavGuruStream(url, label, streamReferer)
    }

    private fun maxstream(embedUrl: String, label: String): JavGuruStream? {
        val clean = embedUrl.substringBefore('#')
        val origin = originOf(clean) ?: return null
        val html = fetch(clean, siteReferer)
        val script = unpack(html) ?: html
        val url = FILE_REGEX.find(script)?.groupValues?.get(1)?.let(::unescape) ?: return null
        return JavGuruStream(url, label, "$origin/")
    }

    private fun emturbovid(embedUrl: String, label: String): JavGuruStream? {
        val clean = embedUrl.substringBefore('#')
        val origin = originOf(clean) ?: return null
        val html = fetch(clean, siteReferer)
        val url = (URL_PLAY_REGEX.find(html)?.groupValues?.get(1)
            ?: DATA_HASH_REGEX.find(html)?.groupValues?.get(1))
            ?.let(::unescape)?.takeIf { it.startsWith("http") } ?: return null
        return JavGuruStream(url, label, "$origin/")
    }

    private fun mixdrop(embedUrl: String, label: String): JavGuruStream? {
        val clean = embedUrl.substringBefore('#').replace("/f/", "/e/")
        val html = fetch(clean, "https://mixdrop.co/")
        val script = unpack(html) ?: html
        val raw = MD_WURL_REGEX.find(script)?.groupValues?.get(1)?.let(::unescape) ?: return null
        val url = when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http") -> raw
            else -> return null
        }
        return JavGuruStream(url, label, "https://mixdrop.co/")
    }

    private fun streamtape(embedUrl: String, label: String): JavGuruStream? {
        val clean = embedUrl.substringBefore('#')
        val html = fetch(clean, siteReferer)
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
        return JavGuruStream(url, label, "$origin/")
    }

    private fun dood(embedUrl: String, label: String): JavGuruStream? {
        val embed = embedUrl.substringBefore('#').replace("/d/", "/e/")
        val first = fetchFull(embed, siteReferer)
        val origin = originOf(first.finalUrl) ?: return null
        val pass = PASS_MD5_REGEX.find(first.body)?.value ?: return null
        val token = pass.substringAfterLast('/')
        val base = fetch("$origin$pass", first.finalUrl).trim()
        if (!base.startsWith("http")) return null
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val random = (1..10).map { alphabet.random() }.joinToString("")
        return JavGuruStream(
            url = "$base$random?token=$token&expiry=${System.currentTimeMillis()}",
            label = label,
            referer = "$origin/",
        )
    }

    private fun voe(embedUrl: String, label: String): JavGuruStream? {
        var pageUrl = embedUrl.substringBefore('#')
        var html = fetch(pageUrl, siteReferer)
        repeat(2) {
            if (html.length < 2_000 && html.contains("window.location.href")) {
                val next = JS_REDIRECT_REGEX.find(html)?.groupValues?.get(1) ?: return@repeat
                pageUrl = next
                html = fetch(pageUrl, siteReferer)
            }
        }
        val origin = originOf(pageUrl) ?: return null
        val url = voeStreamFrom(html) ?: return null
        return JavGuruStream(url, label, "$origin/")
    }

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

    // -------------------------------------------------------------------- HLS

    private fun expandHls(stream: JavGuruStream): List<JavGuruStream> {
        val single = listOf(stream)
        if (!stream.url.substringBefore('?').contains(".m3u8", ignoreCase = true)) return single
        return runCatching {
            val text = fetch(stream.url, stream.referer, stream.referer.trimEnd('/'))
            if (!text.contains("#EXT-X-STREAM-INF")) return single
            val base = URI(stream.url)
            val lines = text.lines()
            val variants = mutableListOf<JavGuruStream>()
            lines.forEachIndexed { i, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
                val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    ?.trim() ?: return@forEachIndexed
                val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                val kbps = (BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L) / 1000
                val tag = if (height > 0) "${height}p" else if (kbps > 0) "${kbps}k" else "auto"
                variants += JavGuruStream(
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

    private fun orderByPreference(streams: List<JavGuruStream>): List<JavGuruStream> {
        if (streams.size < 2) return streams
        val target = JavGuruSettings.preferredQuality.removeSuffix("p").toIntOrNull() ?: return streams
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
