package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

internal object PerverZijaXsftk {

    private const val TAG = "PerverZijaXsftk"

    data class Boot(val id: String, val token: String)

    private val BOOT_CALL = Regex("""XSFTK\s*\.\s*boot\s*\(([^)]*)\)""")
    private val QUOTED = Regex("""["']([^"']+)["']""")
    private val TOKEN_SHAPE = Regex("""^[0-9a-fA-F]+\.\d{6,}$""")
    private val HEIGHT = Regex("""(\d{3,4})\s*p?""")

    fun isGated(playerHtml: String): Boolean = playerHtml.contains("XSFTK")

    fun boot(playerHtml: String, expectedId: String?): Boot? {
        val args = BOOT_CALL.findAll(playerHtml).flatMap { call ->
            QUOTED.findAll(call.groupValues[1]).map { it.groupValues[1] }
        }.toList()
        val token = args.firstOrNull { TOKEN_SHAPE.matches(it) } ?: return null
        val id = args.firstOrNull { expectedId != null && it.equals(expectedId, ignoreCase = true) }
            ?: expectedId
            ?: args.firstOrNull { it != token && it.length >= 16 && it.all { c -> c.isLetterOrDigit() } }
            ?: return null
        return Boot(id, token)
    }

    fun apiUrl(origin: String, boot: Boot, op: String): String =
        "$origin/player/xs1.php?data=${boot.id}&t=${boot.token}&op=$op"

    fun decodeManifest(raw: ByteArray, boot: Boot): String? {
        if (raw.isEmpty()) return null
        val key = MessageDigest.getInstance("SHA-256")
            .digest("M|${boot.id}|${boot.token}".toByteArray(Charsets.UTF_8))
        val out = ByteArray(raw.size) { i -> (raw[i].toInt() xor key[i % key.size].toInt()).toByte() }
        val text = String(out, Charsets.UTF_8).trim()
        return text.takeIf { it.startsWith("{") && it.endsWith("}") }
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

    fun streamsFromManifest(json: String, referer: String): List<PerverZijaStream> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        Log.d(TAG, "manifest keys=${root.keys().asSequence().toList()}")
        val found = LinkedHashMap<String, Int>()
        fun visit(value: Any?, keyHint: String, heightHint: Int) {
            when (value) {
                is JSONObject -> value.keys().forEach { k ->
                    val h = HEIGHT.find(k)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 144..4320 }
                    visit(value.opt(k), k, h ?: heightHint)
                }
                is JSONArray -> for (i in 0 until value.length()) visit(value.opt(i), keyHint, heightHint)
                is String -> {
                    val v = value.trim()
                    val playable = v.startsWith("http", ignoreCase = true) &&
                        (v.substringBefore('?').let { it.endsWith(".m3u8", true) || it.endsWith(".mp4", true) })
                    if (playable) found.putIfAbsent(v, heightHint)
                }
            }
        }
        visit(root, "", 0)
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
