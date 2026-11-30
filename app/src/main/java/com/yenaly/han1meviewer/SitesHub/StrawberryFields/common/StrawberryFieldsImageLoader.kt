package com.yenaly.han1meviewer.SitesHub.StrawberryFields.common

import com.yenaly.han1meviewer.ui.component.ImageHttp
import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.yenaly.han1meviewer.USER_AGENT
import okhttp3.Call
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit

object StrawberryFieldsImageLoader {

    private fun isSiteHost(host: String): Boolean =
        StrawberryFieldsConstants.HOSTNAME.any { host == it || host.endsWith(".$it") }

    private val headerInterceptor = Interceptor { chain ->
        val request = chain.request()
        val builder = request.newBuilder()

        if (request.header("Referer") == null || !isSiteHost(request.url.host)) {
            builder.header("Referer", "${StrawberryFieldsConstants.BASE_URL}/")
        }
        builder.header("User-Agent", USER_AGENT)
            .header("Accept", "image/webp,image/apng,image/jpeg,image/png,*/*;q=0.8")
        chain.proceed(builder.build())
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)
            .dns(HDns())
            .proxySelector(HProxySelector())
            .addInterceptor(headerInterceptor)
            .addInterceptor(StrawberryFieldsImageHostInterceptor)
            .build()
    }

    private val callFactory = Call.Factory { request -> client.newCall(request) }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

    fun downloadClient(): OkHttpClient = client

    fun downloadHeaders(referer: String? = null): Map<String, String> =
        mapOf("Referer" to (referer ?: "${StrawberryFieldsConstants.BASE_URL}/"))

    private fun build(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { callFactory })) }
            .crossfade(true)
            .diskCache(
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("strawberryfields_image_cache").toOkioPath())
                    .maxSizeBytes(512L * 1024 * 1024)
                    .build()
            )
            .build()
}
