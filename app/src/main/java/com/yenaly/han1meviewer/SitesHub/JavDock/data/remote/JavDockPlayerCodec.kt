package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import android.util.Base64

/**
 * Decoder for the javdock `/api/play/` flow (reverse-engineered, not compiled).
 *
 * key   = reverse(base64(postId + (if (live) "_0x48107a" else "undefined")))
 * plain = base64Decode(RC4(key, base64Decode(input)))
 *
 * live = true  : decodes the `data-ts-live` attribute of `#player-wrapper` into the `sources` token.
 * live = false : decodes `data` / `reserve[].data` fields of the `/api/play/` response.
 */
object JavDockPlayerCodec {

    fun decode(postId: String, input: String, live: Boolean): String {
        val seed = postId + if (live) "_0x48107a" else "undefined"
        val key = Base64.encodeToString(seed.toByteArray(), Base64.NO_WRAP)
            .reversed().toByteArray()
        val cipher = Base64.decode(input, Base64.DEFAULT)
        val out = rc4(key, cipher)
        return String(Base64.decode(out, Base64.DEFAULT), Charsets.UTF_8)
    }

    private fun rc4(key: ByteArray, data: ByteArray): ByteArray {
        val s = IntArray(256) { it }
        var j = 0
        for (i in 0 until 256) {
            j = (j + s[i] + (key[i % key.size].toInt() and 0xFF)) and 0xFF
            s[i] = s[j].also { s[j] = s[i] }
        }
        var i = 0
        j = 0
        val res = ByteArray(data.size)
        for (n in data.indices) {
            i = (i + 1) and 0xFF
            j = (j + s[i]) and 0xFF
            s[i] = s[j].also { s[j] = s[i] }
            res[n] = (data[n].toInt() xor s[(s[i] + s[j]) and 0xFF]).toByte()
        }
        return res
    }
}
