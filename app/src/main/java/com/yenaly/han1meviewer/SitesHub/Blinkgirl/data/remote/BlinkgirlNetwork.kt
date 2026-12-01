package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare.BlinkgirlCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.network.interceptor.UrlLoggingInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.UserAgentInterceptor
import com.yenaly.han1meviewer.util.applicationContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

object BlinkgirlNetwork {

    @Volatile private var _service: BlinkgirlService? = null
    @Volatile private var _client: OkHttpClient? = null
    @Volatile private var _streamClient: OkHttpClient? = null
    @Volatile private var _cookieJar: BlinkgirlCookieJar? = null

    val baseUrl: String get() = BlinkgirlConstants.BASE_URL

    val service: BlinkgirlService
        get() { ensure(); return _service!! }

    val sharedOkHttpClient: OkHttpClient
        get() { ensure(); return _client!! }

    val streamClient: OkHttpClient
        get() { ensure(); return _streamClient!! }

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BlinkgirlConstants.REFERER,
        "Origin" to BlinkgirlConstants.BASE_URL,
        "Accept" to "*/*",
    )

    @Synchronized
    private fun ensure() {
        if (_service != null && _client != null && _streamClient != null) return
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor(UserAgentInterceptor)
            .addInterceptor(UrlLoggingInterceptor())
            .cookieJar(_cookieJar ?: BlinkgirlCookieJar().also { _cookieJar = it })
            .addInterceptor(BlinkgirlCloudflareInterceptor(applicationContext))
            .dns(HDns())
            .proxySelector(HProxySelector())
            .build()
        _client = client
        _streamClient = client.newBuilder()
            .readTimeout(60, TimeUnit.SECONDS)
            .apply { interceptors().removeAll { it is BlinkgirlCloudflareInterceptor } }
            .build()
        _service = Retrofit.Builder()
            .baseUrl(baseUrl + "/")
            .client(client)
            .build()
            .create(BlinkgirlService::class.java)
    }

    fun clearCookies() {
        _cookieJar?.clearCookies()
        _cookieJar = null
        rebuildNetwork()
    }

    fun rebuildNetwork() {
        _service = null
        _client = null
        _streamClient = null
    }
}
