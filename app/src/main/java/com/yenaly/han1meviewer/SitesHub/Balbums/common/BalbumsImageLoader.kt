package com.yenaly.han1meviewer.SitesHub.Balbums.common

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteImageLoaderEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.ui.component.ImageHttp
import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.yenaly.han1meviewer.SitesHub.Balbums.cloudflare.BalbumsCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsNetwork
import com.yenaly.han1meviewer.USER_AGENT
import okhttp3.Call
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit

@Singleton
class BalbumsImageLoader @Inject constructor(
    private val balbumsNetwork: BalbumsNetwork,
) {

    /** Thumbnails need the listing site as Referer; signed CDN images need bunkr as Referer + Origin. */
    private val refererInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
            .header("User-Agent", USER_AGENT)
            .header("Accept", "image/webp,image/apng,image/jpeg,image/png,*/*;q=0.8")
        if (BalbumsConstants.needsBunkrHeaders(original.url.host)) {
            builder.header("Referer", BalbumsConstants.BUNKR_REFERER)
                .header("Origin", BalbumsConstants.BUNKR_URL)
        } else {
            builder.header("Referer", BalbumsConstants.REFERER)
        }
        chain.proceed(builder.build())
    }

    private val siteClient: OkHttpClient by lazy {
        val builder = balbumsNetwork.sharedOkHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)
            .cookieJar(CookieJar.NO_COOKIES)
        builder.interceptors().removeAll { it is BalbumsCloudflareInterceptor }
        builder.addInterceptor(refererInterceptor).build()
    }

    private val callFactory = Call.Factory { request -> siteClient.newCall(request) }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

    private fun build(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { callFactory })) }
            .crossfade(true)
            .diskCache(
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("balbums_image_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            )
            .build()

    companion object {
        private fun bridge(): BalbumsImageLoader =
            SiteImageLoaderEntryPoint.get(applicationContext).balbumsImageLoader()

        fun get(context: Context): ImageLoader = bridge().get(context)
    }
}
