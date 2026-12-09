package com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network

import android.util.Log
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.util.toLogString
import com.yenaly.han1meviewer.util.toLoginCookieList
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "HCookieJar"

class HCookieJar : CookieJar {

    companion object {
        @JvmStatic
        val cookieMap: MutableMap<String, Cookie> = ConcurrentHashMap()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val merged = LinkedHashMap<String, Pair<Cookie, String>>()
        cookieMap.values
            .filter { it.matches(url) }
            .sortedByDescending { it.path.length }
            .forEach { merged.putIfAbsent(it.name, it to "server") }
        Preferences.cloudFlareCookieStateFlow.value.toLoginCookieList(url.host).forEach {
            merged.putIfAbsent(it.name, it to "cf")
        }
        Preferences.loginCookieStateFlow.value.toLoginCookieList(url.host).forEach {
            merged.putIfAbsent(it.name, it to "login")
        }
        userLangCookie(url.host)?.let { merged[it.name] = it to "lang" }

        val trace = merged.values.joinToString(prefix = "[", postfix = "]") {
            "${it.first.toLogString()}(${it.second})"
        }
        Log.d(TAG, "loadForRequest for ${url.host}: $trace")
        return merged.values.map { it.first }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        cookies.forEach { cookieMap["${it.name}|${it.path}"] = it }
        val trace = cookies.joinToString(prefix = "[", postfix = "]") { it.toLogString() }
        Log.d(TAG, "saveFromResponse for ${url.host}: $trace")
    }

    private fun userLangCookie(domain: String): Cookie? = runCatching {
        Cookie.Builder().domain(domain).name("user_lang").value(Preferences.videoLanguage).build()
    }.getOrNull()
}
