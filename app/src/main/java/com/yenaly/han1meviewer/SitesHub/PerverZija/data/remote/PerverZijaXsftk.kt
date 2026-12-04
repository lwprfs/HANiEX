package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Signed-token ("XSFTK") layer of the xtremestream player.
 *
 * Everything that is documented by the site's own scripts is implemented here:
 *  - the boot call `XSFTK.boot("<hex id>", "<hex>.<expiry>", player)` in the player page,
 *  - header `X-XS-P: 1` on every API op,
 *  - `op=manifest` answers octet-stream bytes XORed with SHA-256("M|<id>|<token>").
 *
 * The exact API URL layout and the manifest schema are NOT confirmed by any file in this
 * project (see [apiUrl] and [streamsFromManifest]); both are isolated here so they can be
 * corrected in one place once a captured player session is available.
 */
internal object PerverZijaXsftk {

    private const val TAG = "PerverZijaXsftk"

    data class Boot(val id: String, val token: String)

    private val BOOT_CALL = Regex("""XSFTK\s*\.\s*boot\s*\(([^)]*)\)""")
    private val QUOTED = Regex("""["']([^"']+)["']""")
    private val TOKEN_SHAPE = Regex("""^[0-9a-fA-F]+\.\d{6,}$""")
    private val HEIGHT = Regex("""(\d{3,4})\s*p?""")

    fun isGated(playerHtml: String): Boolean = playerHtml.contains("XSFTK")

    /** Id and token of the boot call; [expectedId] is the player URL's `data=` value. */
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

    /** UNVERIFIED layout: `<origin>/player/xs1.php?data=<id>&t=<token>&op=<op>`. */
    fun apiUrl(origin: String, boot: Boot, op: String): String =
        "$origin/player/xs1.php?data=${boot.id}&t=${boot.token}&op=$op"

    /** Decodes the `op=manifest` body to its JSON text, or null when it is not a JSON object. */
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

    /**
     * Collects directly playable URLs from a decoded manifest (any string value that is an
     * absolute http(s) m3u8/mp4 URL, or a `master`/`hls`/`playlist`/`file`/`src` string).
     * Returns an empty list when the manifest only carries segment tables, which need the
     * site-specific playlist synthesis that is not available here.
     */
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
