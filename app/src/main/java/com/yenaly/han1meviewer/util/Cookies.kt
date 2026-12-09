package com.yenaly.han1meviewer.util

import android.util.Log
import okhttp3.Cookie

private const val TAG = "CookieString"

@JvmInline
value class CookieString(val cookie: String)

fun CookieString.toLoginCookieList(domain: String): List<Cookie> =
    cookie.toLoginCookieList(domain)

fun String.toLoginCookieList(domain: String): List<Cookie> {
    val cookieList = mutableListOf<Cookie>()
    split(';').forEachIndexed { index, fragment ->
        if (fragment.isNotBlank()) {
            val name = fragment.substringBefore('=').trim()
            val value = fragment.substringAfter('=').trim()
            val cleanedName = name.cleanCookiePart()
            val cleanValue = value.cleanCookiePart()
            if (cleanedName.isNotEmpty()) {
                try {
                    cookieList += Cookie.Builder()
                        .domain(domain)
                        .name(cleanedName)
                        .value(cleanValue)
                        .build()
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "无效片段已跳过: name=$cleanedName, error=${e.message}")
                }
            } else {
                Log.w(TAG, "第 ${index + 1} 段键名为空，已跳过")
            }
        }
    }
    return cookieList
}

fun Cookie.toLogString(): String = "${name}#${value.shortHash()}@${domain}${path}"

fun CookieString.toLogString(): String = cookie.split(';').mapNotNull { fragment ->
    val name = fragment.substringBefore('=').cleanCookiePart()
    if (name.isEmpty()) null else "$name#${fragment.substringAfter('=').cleanCookiePart().shortHash()}"
}.joinToString(prefix = "[", postfix = "]")

private fun String.cleanCookiePart(): String = trim().filter { it.code in 0x20..0x7E }
