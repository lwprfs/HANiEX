package com.yenaly.han1meviewer.util

import android.util.Log
import okhttp3.Cookie

private const val TAG = "CookieString"

@JvmInline
value class CookieString(val cookie: String)

/**
 * 主要用於 [HCookieJar][com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HCookieJar]，最好不要用到其他地方。
 *
 * 不再在这里附带 `user_lang`：语言 cookie 由 HCookieJar 统一只发一条。
 */
fun CookieString.toLoginCookieList(domain: String): List<Cookie> =
    cookie.toLoginCookieList(domain)

/** 把 `a=b; c=d` 形式的字符串解析成 [Cookie] 列表。 */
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
                    // 只记录键名，不输出值
                    Log.w(TAG, "无效片段已跳过: name=$cleanedName, error=${e.message}")
                }
            } else {
                Log.w(TAG, "第 ${index + 1} 段键名为空，已跳过")
            }
        }
    }
    return cookieList
}

/** 日志用：`name#哈希`，附 domain/path；不输出 cookie 值本身。 */
fun Cookie.toLogString(): String = "${name}#${value.shortHash()}@${domain}${path}"

/** 日志用：输出为 `[name#哈希, …]`；键值的清洗规则与 [toLoginCookieList] 一致，哈希可直接对比。 */
fun CookieString.toLogString(): String = cookie.split(';').mapNotNull { fragment ->
    val name = fragment.substringBefore('=').cleanCookiePart()
    if (name.isEmpty()) null else "$name#${fragment.substringAfter('=').cleanCookiePart().shortHash()}"
}.joinToString(prefix = "[", postfix = "]")

/** 去掉首尾空白与不可打印字符。 */
private fun String.cleanCookiePart(): String = trim().filter { it.code in 0x20..0x7E }
