package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.util.logHost

import android.util.Base64
import android.util.Log
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinySource
import com.yenaly.han1meviewer.util.applicationContext
import okhttp3.Request
import org.json.JSONObject
import dagger.Lazy
import java.io.IOException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** The video host answered with an error (or could not be reached when [httpCode] is 0). */
class CandidShinyHostException(
    val host: String,
    val httpCode: Int,
    val detail: String = "",
) : IOException("$host HTTP $httpCode $detail".trim())

/** The video host was reached but nothing playable could be taken from it. */
class CandidShinyUnsupportedHostException(
    val host: String,
    val detail: String = "",
) : IOException("$host: $detail".trim())

data class CandidShinyResolveResult(
    val sources: List<CandidShinySource>,
    /** Human readable reason, empty when [sources] is not empty. */
    val error: String,
)

@Singleton
class CandidShinyStreamResolver @Inject constructor(
    private val candidShinyNetwork: Lazy<CandidShinyNetwork>,
) {

    private val PCR_REGEX = Regex("""window\.__PCr\s*=\s*['"]([A-Za-z0-9+/=_\-\s]+)['"]""")
    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:m3u8|mp4)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val HEIGHT_REGEX = Regex("""(\d{3,4})\s*p""", RegexOption.IGNORE_CASE)
    private val PACKED_REGEX = Regex(
        """\}\('((?:[^'\\]|\\.)*)',\s*(\d+),\s*(\d+),\s*'((?:[^'\\]|\\.)*)'\.split\('\|'\)""",
    )
    private val DOOD_PASS_REGEX = Regex("""/pass_md5/[A-Za-z0-9_\-/]+""")
    private val DOOD_TOKEN_REGEX = Regex("""[?&]token=([A-Za-z0-9]+)""")

    fun resolve(embeds: List<String>, pageUrl: String): CandidShinyResolveResult {
        val errors = LinkedHashMap<String, String>()
        for (embed in embeds.take(MAX_EMBEDS)) {
            val host = CandidShinyConstants.hostOf(embed).ifBlank { embed.logHost() }
            try {
                val sources = resolveOne(embed, pageUrl)
                if (sources.isNotEmpty()) return CandidShinyResolveResult(sources, "")
                errors.putIfAbsent(host, text(R.string.candidshiny_err_host_unsupported, host))
            } catch (e: CandidShinyHostException) {
                Log.w(TAG, "host failed ${e.host}: HTTP ${e.httpCode} ${e.detail}")
                errors[host] = describe(e)
            } catch (e: CandidShinyUnsupportedHostException) {
                Log.w(TAG, "host unsupported ${e.host}: ${e.detail}")
                errors[host] = if (e.detail.isBlank()) {
                    text(R.string.candidshiny_err_host_unsupported, host)
                } else {
                    text(R.string.candidshiny_err_host_message, host, e.detail)
                }
            } catch (e: Exception) {
                Log.w(TAG, "resolve failed for ${embed.logHost()}", e)
                errors[host] = text(
                    R.string.candidshiny_err_host_network,
                    host,
                    e.message ?: e.javaClass.simpleName,
                )
            }
        }
        val message = errors.values.joinToString("\n")
            .ifBlank { text(R.string.candidshiny_err_no_link) }
        return CandidShinyResolveResult(emptyList(), message)
    }

    private fun text(id: Int, vararg args: Any): String = applicationContext.getString(id, *args)

    fun describe(e: CandidShinyHostException): String = when {
        e.httpCode in 500..599 -> text(R.string.candidshiny_err_host_down, e.host, e.httpCode)
        e.httpCode == 401 || e.httpCode == 403 || e.httpCode == 429 ->
            text(R.string.candidshiny_err_host_blocked, e.host, e.httpCode)
        e.httpCode > 0 -> text(R.string.candidshiny_err_host_http, e.host, e.httpCode)
        else -> text(R.string.candidshiny_err_host_network, e.host, e.detail.ifBlank { "?" })
    }

    private fun isIgnored(url: String): Boolean = CandidShinyConstants.isIgnoredMediaHost(url)

    private fun resolveOne(embedUrl: String, pageUrl: String): List<CandidShinySource> =
        if (CandidShinyConstants.streamIdOf(embedUrl) != null) {
            resolveStreamcash(embedUrl, pageUrl)
        } else {
            resolveExternal(embedUrl, pageUrl)
        }

    // ---------------------------------------------------------------- streamcash (unchanged)

    private fun decodeConfig(html: String): JSONObject? {
        val raw = PCR_REGEX.find(html)?.groupValues?.get(1)?.replace(Regex("\\s"), "") ?: return null
        val bytes = runCatching { Base64.decode(raw, Base64.DEFAULT) }
            .recoverCatching { Base64.decode(raw, Base64.URL_SAFE) }
            .getOrNull() ?: return null
        return runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull()
    }

    private fun resolveStreamcash(embedUrl: String, pageUrl: String): List<CandidShinySource> {
        val request = Request.Builder()
            .url(embedUrl)
            .header("Referer", pageUrl)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .build()
        val html = runCatching {
            candidShinyNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for ${embedUrl.logHost()}")
                    ""
                } else {
                    resp.body.string()
                }
            }
        }.onFailure { Log.w(TAG, "embed fetch failed for ${embedUrl.logHost()}", it) }
            .getOrDefault("")

        val urls = LinkedHashSet<String>()
        decodeConfig(html)?.optString("src").orEmpty()
            .replace("\\/", "/")
            .takeIf { it.startsWith("http") }
            ?.let(urls::add)

        if (urls.isEmpty()) {
            MEDIA_REGEX.findAll(html.replace("\\/", "/").replace("&amp;", "&"))
                .forEach { urls.add(it.value) }
        }

        val usable = urls.filter { !isIgnored(it) }.ifEmpty {
            listOfNotNull(CandidShinyConstants.streamIdOf(embedUrl)?.let(CandidShinyConstants::hlsUrl))
        }
        return toSources(usable, CandidShinyConstants.STREAM_REFERER)
    }

    private fun toSources(urls: List<String>, referer: String): List<CandidShinySource> =
        urls.mapIndexed { index, url ->
            val height = HEIGHT_REGEX.find(url.substringBefore('?').substringAfterLast('/'))
                ?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val label = when {
                height > 0 -> "${height}p"
                urls.size == 1 -> "Default"
                else -> "Source ${index + 1}"
            }
            CandidShinySource(label = label, url = url, height = height, referer = referer)
        }.distinctBy { it.label }.sortedByDescending { it.height }

    // ------------------------------------------------------------------ other video hosts

    private fun originOf(url: String): String {
        val u = runCatching { java.net.URI(url) }.getOrNull() ?: return ""
        val host = u.host ?: return ""
        return "${u.scheme ?: "https"}://$host/"
    }

    private fun fetchText(url: String, headers: Map<String, String> = emptyMap()): String {
        val host = CandidShinyConstants.hostOf(url)
        val builder = Request.Builder().url(url)
            .header("Accept", "text/html,application/xhtml+xml,application/json,*/*;q=0.8")
        headers.forEach { (k, v) -> builder.header(k, v) }
        return try {
            candidShinyNetwork.get().sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
                val body = runCatching { resp.body.string() }.getOrDefault("")
                if (!resp.isSuccessful) {
                    val apiError = runCatching { JSONObject(body).optString("error") }
                        .getOrDefault("")
                    throw CandidShinyHostException(host, resp.code, apiError)
                }
                body
            }
        } catch (e: CandidShinyHostException) {
            throw e
        } catch (e: IOException) {
            throw CandidShinyHostException(host, 0, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun resolveExternal(embedUrl: String, pageUrl: String): List<CandidShinySource> {
        val host = CandidShinyConstants.hostOf(embedUrl)
        val referer = originOf(embedUrl)
        val html = fetchText(
            embedUrl,
            mapOf("Referer" to pageUrl, "Accept-Language" to "en-US,en;q=0.9"),
        )

        if (html.contains("Byse Frontend", ignoreCase = true) ||
            html.contains("video-embed-mode")
        ) {
            val code = embedUrl.substringBefore('?').substringBefore('#')
                .trimEnd('/').substringAfterLast('/')
            return resolveByse(embedUrl, code, pageUrl)
        }

        if (html.contains("/pass_md5/")) {
            resolveDood(embedUrl, host, html)?.let { return it }
        }

        val texts = ArrayList<String>()
        texts += html
        texts.addAll(unpackAll(html))

        val urls = LinkedHashSet<String>()
        texts.forEach { raw ->
            MEDIA_REGEX.findAll(raw.replace("\\/", "/").replace("&amp;", "&")).forEach { m ->
                if (!isIgnored(m.value)) urls.add(m.value)
            }
        }
        if (urls.isEmpty()) return emptyList()
        return toSources(urls.toList(), referer)
    }

    /**
     * Hosts built on the "Byse" player (bysevepoin.com and mirrors): the page is a script app and
     * the playback info comes encrypted from /api/videos/{code}/embed/playback.
     */
    private fun resolveByse(embedUrl: String, code: String, pageUrl: String): List<CandidShinySource> {
        val host = CandidShinyConstants.hostOf(embedUrl)
        val referer = originOf(embedUrl)
        if (code.isBlank()) throw CandidShinyUnsupportedHostException(host)
        val parentHost = CandidShinyConstants.hostOf(pageUrl).removePrefix("www.")
        val body = fetchText(
            "${referer}api/videos/$code/embed/playback",
            mapOf(
                "Referer" to embedUrl,
                "Accept" to "application/json",
                "X-Embed-Origin" to parentHost,
                "X-Embed-Referer" to pageUrl,
                "X-Embed-Parent" to pageUrl,
            ),
        )
        val root = runCatching { JSONObject(body) }.getOrNull()
            ?: throw CandidShinyUnsupportedHostException(host)
        val playback = root.optJSONObject("playback")
            ?: throw CandidShinyUnsupportedHostException(
                host,
                root.optString("error").ifBlank { text(R.string.candidshiny_err_host_check) },
            )
        val decrypted = runCatching { decryptByse(host, playback) }.getOrElse {
            Log.w(TAG, "playback decrypt failed for $host", it)
            throw CandidShinyUnsupportedHostException(host)
        }
        val sourcesJson = decrypted.optJSONArray("sources")
            ?: throw CandidShinyUnsupportedHostException(host)
        val result = ArrayList<CandidShinySource>()
        for (i in 0 until sourcesJson.length()) {
            val s = sourcesJson.optJSONObject(i) ?: continue
            val url = s.optString("url").replace("\\/", "/")
            if (!url.startsWith("http") || isIgnored(url)) continue
            val height = s.optInt("height", 0).takeIf { it > 0 }
                ?: HEIGHT_REGEX.find(s.optString("label") + " " + s.optString("quality"))
                    ?.groupValues?.get(1)?.toIntOrNull()
                ?: 0
            val label = when {
                height > 0 -> "${height}p"
                s.optString("label").isNotBlank() -> s.optString("label")
                s.optString("quality").isNotBlank() -> s.optString("quality")
                else -> "Source ${result.size + 1}"
            }
            result += CandidShinySource(label = label, url = url, height = height, referer = referer)
        }
        return result.distinctBy { it.label }.sortedByDescending { it.height }
    }

    private fun b64url(value: String): ByteArray =
        Base64.decode(value, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

    private fun decryptByse(host: String, playback: JSONObject): JSONObject {
        val partsJson = playback.optJSONArray("key_parts")
            ?: throw CandidShinyUnsupportedHostException(host)
        val parts = List(partsJson.length()) { partsJson.optString(it) }
        val version = playback.opt("version")?.toString()?.trim()?.toIntOrNull()
        val picked = if (version != null && version in 1..20) {
            val a = version
            val b = 31 - version
            if (a in 1..parts.size && b in 1..parts.size) listOf(parts[a - 1], parts[b - 1]) else parts
        } else {
            parts
        }.filter { it.isNotEmpty() }
        val key = picked.map(::b64url).fold(ByteArray(0)) { acc, bytes -> acc + bytes }
        val iv = b64url(playback.getString("iv"))
        val payload = b64url(playback.getString("payload"))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        val plain = cipher.doFinal(payload)
        return JSONObject(String(plain, Charsets.UTF_8))
    }

    /** DoodStream style hosts: /pass_md5/ returns the url prefix, a random suffix and token follow. */
    private fun resolveDood(embedUrl: String, host: String, html: String): List<CandidShinySource>? {
        val pass = DOOD_PASS_REGEX.find(html)?.value ?: return null
        val token = DOOD_TOKEN_REGEX.find(html)?.groupValues?.get(1) ?: pass.substringAfterLast('/')
        val origin = originOf(embedUrl)
        val prefix = fetchText(origin.trimEnd('/') + pass, mapOf("Referer" to embedUrl)).trim()
        if (!prefix.startsWith("http")) return null
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val random = (1..10).map { alphabet.random() }.joinToString("")
        val url = "$prefix$random?token=$token&expiry=${System.currentTimeMillis()}"
        Log.i(TAG, "dood style source on $host")
        return listOf(CandidShinySource(label = "Default", url = url, height = 0, referer = origin))
    }

    // ------------------------------------------------------------- p.a.c.k.e.d javascript

    private fun unpackAll(html: String): List<String> =
        PACKED_REGEX.findAll(html).mapNotNull { m ->
            runCatching {
                unpack(
                    payload = m.groupValues[1].replace("\\'", "'").replace("\\\\", "\\"),
                    radix = m.groupValues[2].toInt(),
                    words = m.groupValues[4].split('|'),
                )
            }.getOrNull()
        }.toList()

    private fun unpack(payload: String, radix: Int, words: List<String>): String {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        fun decode(word: String): Int {
            var n = 0
            for (ch in word) {
                val d = alphabet.indexOf(ch)
                if (d < 0 || d >= radix) return -1
                n = n * radix + d
            }
            return n
        }
        return Regex("""\b\w+\b""").replace(payload) { m ->
            val index = decode(m.value)
            if (index in words.indices && words[index].isNotEmpty()) words[index] else m.value
        }
    }

    companion object {
        private const val TAG = "CandidShinyResolver"
        private const val MAX_EMBEDS = 3
    }
}
