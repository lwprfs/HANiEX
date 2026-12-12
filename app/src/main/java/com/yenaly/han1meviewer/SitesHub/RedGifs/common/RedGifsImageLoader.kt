@file:OptIn(coil3.annotation.ExperimentalCoilApi::class)

package com.yenaly.han1meviewer.SitesHub.RedGifs.common

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteImageLoaderEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.yenaly.han1meviewer.logic.network.NoFailureCacheStrategy
import coil3.request.crossfade
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsNetwork
import okhttp3.Call
import okio.Path.Companion.toOkioPath
import dagger.Lazy

@Singleton
class RedGifsImageLoader @Inject constructor(
    private val redGifsNetwork: Lazy<RedGifsNetwork>,
) {

    private val callFactory = Call.Factory { request ->
        redGifsNetwork.get().streamClient.newCall(request)
    }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

    private fun build(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { callFactory }, cacheStrategy = { NoFailureCacheStrategy }))
            }
            .diskCache(
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("redgifs_image_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            )
            .crossfade(true)
            .build()

    companion object {
        private fun bridge(): RedGifsImageLoader =
            SiteImageLoaderEntryPoint.get(applicationContext).redGifsImageLoader()

        fun get(context: Context): ImageLoader = bridge().get(context)
    }
}
