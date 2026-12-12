package com.yenaly.han1meviewer.SitesHub.MissAV.data.remote
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.network.interceptor.UrlLoggingInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.UserAgentInterceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

import com.yenaly.han1meviewer.SitesHub.MissAV.cloudflare.MissAvCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvConstants
@Singleton
class MissAvNetwork @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    @Volatile
    private var _missAvService: MissAvService? = null
    @Volatile
    private var _baseUrl: String? = null
    @Volatile
    private var _okHttpClient: OkHttpClient? = null

    val missAvService: MissAvService
        get() {
            val currentBaseUrl = Preferences.missAvBaseUrl
            if (_missAvService == null || _baseUrl != currentBaseUrl) {
                _baseUrl = currentBaseUrl
                _missAvService = createService(currentBaseUrl)
            }
            return _missAvService!!
        }

    private fun createService(baseUrl: String): MissAvService {
        val client = createOkHttpClient(baseUrl)
        _okHttpClient = client

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .build()
            .create(MissAvService::class.java)
    }

    private fun createOkHttpClient(baseUrl: String): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(UserAgentInterceptor)
            .addInterceptor(UrlLoggingInterceptor())
            .addInterceptor(MissAvCloudflareInterceptor(context))
            .addInterceptor { chain ->
                val original = chain.request()
                val edgeCacheOk = original.header("X-Allow-Edge-Cache") != null
                val builder = original.newBuilder().removeHeader("X-Allow-Edge-Cache")
                val host = original.url.host
                val isSiteHost = MissAvConstants.MISSAV_HOSTNAME.any { host == it || host.endsWith(".$it") }
                // Mirror requests must carry their own origin, API hosts (recombee) the main site's.
                val siteOrigin = if (isSiteHost) "${original.url.scheme}://$host" else baseUrl.trimEnd('/')
                val sameSiteGet = original.method == "GET" && isSiteHost
                // Browsers don't send Origin on same-origin GET navigations; sending it (together
                // with no-cache) makes page requests look like bot traffic and bypass the edge cache.
                if (!sameSiteGet) builder.addHeader("Origin", siteOrigin)
                builder.addHeader("Referer", "$siteOrigin/")
                if (original.header("Accept") == null) {
                    builder.addHeader("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                }
                builder.addHeader("Accept-Language", "en-US,en;q=0.9")
                if (!edgeCacheOk) builder.addHeader("Cache-Control", "no-cache")
                chain.proceed(builder.build())
            }
            .cookieJar(MissAvCookieJar())
            .dns(HDns())
            .proxySelector(HProxySelector())
            .build()
    }

    val downloadOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(UserAgentInterceptor)
            .cookieJar(MissAvCookieJar())
            .dns(HDns())
            .proxySelector(HProxySelector())
            .build()
    }

    fun rebuildNetwork() {
        _missAvService = null
        _baseUrl = null
        _okHttpClient = null
    }

    companion object {
        fun get(): MissAvNetwork = SiteNetworkEntryPoint.get(applicationContext).missAvNetwork()
    }
}
