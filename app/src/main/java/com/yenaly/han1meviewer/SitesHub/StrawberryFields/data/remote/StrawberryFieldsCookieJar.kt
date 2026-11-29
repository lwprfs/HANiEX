package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/** In-memory session cookies only. */
class StrawberryFieldsCookieJar : CookieJar {

    private val cookieStore = mutableMapOf<String, MutableMap<String, Cookie>>()

    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        synchronized(cookieStore) { cookieStore[url.host]?.values?.toList().orEmpty() }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(cookieStore) {
            val bucket = cookieStore.getOrPut(url.host) { mutableMapOf() }
            cookies.forEach { bucket[it.name] = it }
        }
    }
}
