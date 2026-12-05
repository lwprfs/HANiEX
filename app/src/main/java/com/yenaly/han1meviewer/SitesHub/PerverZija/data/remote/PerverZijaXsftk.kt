package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.security.MessageDigest
import java.util.Base64

internal object PerverZijaXsftk {

    private const val TAG = "PerverZijaXsftk"

    data class Boot(val id: String, val token: String)

    private val BOOT_CALL = Regex(
        """XSFTK\s*\.\s*boot\s*\(([^)]*)\)""",
        RegexOption.IGNORE_CASE,
    )
    private val QUOTED = Regex("""["'`]([^"'`]+)["'`]""")
    private val TOKEN_SHAPE = Regex("""^[0-9a-fA-F]+\.\d{6,}$""")
    private val TOKEN_ANYWHERE = Regex("""[0-9a-fA-F]{6,}\.\d{6,}""")
    private val HEIGHT = Regex("""(\d{3,4})\s*p?""")
    private val HEIGHT_IN_PATH = Regex("""/(\d{3,4})p?(?:_enc)?/""")
    private const val HLS_DATA_PREFIX = "data:application/vnd.apple.mpegurl;base64,"

    fun isGated(playerHtml: String): Boolean =
        playerHtml.contains("XSFTK", ignoreCase = true) || playerHtml.contains("xs1.php")

    fun boot(playerHtml: String, expectedId: String?): Boot? {
        val args = BOOT_CALL.findAll(playerHtml).flatMap { call ->
            QUOTED.findAll(call.groupValues[1]).map { it.groupValues[1] }
        }.toList()
        val token = args.firstOrNull { TOKEN_SHAPE.matches(it) }
            ?: TOKEN_ANYWHERE.find(playerHtml)?.value
            ?: return null
        val id = args.firstOrNull { expectedId != null && it.equals(expectedId, ignoreCase = true) }
            ?: expectedId
            ?: args.firstOrNull { it != token && it.length >= 16 && it.all { c -> c.isLetterOrDigit() } }
            ?: return null
        return Boot(id, token)
    }

    fun apiUrl(origin: String, boot: Boot, op: String): String =
        "$origin/player/xs1.php?data=${boot.id}&t=${boot.token}&op=$op"

    private fun looksLikeJson(s: String): Boolean =
        (s.startsWith("{") && s.endsWith("}")) || (s.startsWith("[") && s.endsWith("]"))

    fun decodeManifest(raw: ByteArray, boot: Boot): String? {
        if (raw.isEmpty()) return null
        val plain = String(raw, Charsets.UTF_8).removePrefix("\uFEFF").trim()
        if (looksLikeJson(plain)) return plain
        val key = MessageDigest.getInstance("SHA-256")
            .digest("M|${boot.id}|${boot.token}".toByteArray(Charsets.UTF_8))
        val out = ByteArray(raw.size) { i -> (raw[i].toInt() xor key[i % key.size].toInt()).toByte() }
        val text = String(out, Charsets.UTF_8).removePrefix("\uFEFF").trim()
        return text.takeIf(::looksLikeJson)
    }

    fun fetchManifest(
        client: okhttp3.OkHttpClient,
        playerUrl: String,
        origin: String,
        boot: Boot,
    ): String? = runCatching {
        val request = Request.Builder()
            .url(apiUrl(origin, boot, "manifest"))
            .header("X-XS-P", "1")
            .header("Referer", playerUrl)
            .header("Origin", origin)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            decodeManifest(resp.body.bytes(), boot)
        }
    }.onFailure { Log.w(TAG, "manifest failed", it) }.getOrNull()

    private fun heightFromUrl(url: String): Int =
        HEIGHT_IN_PATH.find(url)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 144..4320 } ?: 0

    private fun normalizePlayable(raw: String, referer: String): String? {
        val v = raw.trim()
        if (v.isEmpty()) return null
        if (v.startsWith("#EXTM3U")) {
            return HLS_DATA_PREFIX + Base64.getEncoder().encodeToString(v.toByteArray(Charsets.UTF_8))
        }
        if (v.startsWith("data:application/vnd.apple.mpegurl", ignoreCase = true) ||
            v.startsWith("data:application/x-mpegurl", ignoreCase = true)
        ) return v
        val abs = if (v.startsWith("//")) "https:$v" else v
        val path = abs.substringBefore('?')
        if (!(path.endsWith(".m3u8", true) || path.endsWith(".mp4", true))) return null
        return when {
            abs.startsWith("http", ignoreCase = true) -> abs
            abs.startsWith("/") -> referer.trimEnd('/') + abs
            else -> null
        }
    }

    private fun describeShape(value: Any?, depth: Int = 0): String = when {
        depth > 4 -> "…"
        value is JSONObject -> value.keys().asSequence().joinToString(",", "{", "}") { k ->
            "$k:" + describeShape(value.opt(k), depth + 1)
        }
        value is JSONArray -> "[" + (if (value.length() > 0) describeShape(value.opt(0), depth + 1) else "") +
            "]x${value.length()}"
        value is String -> "str(${value.length})"
        else -> value?.javaClass?.simpleName ?: "null"
    }

    fun streamsFromManifest(json: String, referer: String): List<PerverZijaStream> {
        val root = runCatching { JSONTokener(json).nextValue() }.getOrNull()
        if (root !is JSONObject && root !is JSONArray) return emptyList()
        val found = LinkedHashMap<String, Int>()
        fun visit(value: Any?, heightHint: Int) {
            when (value) {
                is JSONObject -> value.keys().forEach { k ->
                    val h = HEIGHT.find(k)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 144..4320 }
                    visit(value.opt(k), h ?: heightHint)
                }
                is JSONArray -> for (i in 0 until value.length()) visit(value.opt(i), heightHint)
                is String -> normalizePlayable(value, referer)?.let { url ->
                    found.putIfAbsent(url, if (heightHint > 0) heightHint else heightFromUrl(url))
                }
            }
        }
        visit(root, 0)
        if (found.isEmpty()) {
            Log.w(TAG, "manifest had no playable entries; shape=${describeShape(root)}")
        }
        return found.entries.map { (url, h) ->
            PerverZijaStream(
                label = if (h > 0) "${h}p" else "Auto",
                url = url,
                referer = referer,
                height = h,
            )
        }.sortedByDescending { it.height }
    }
}
