package com.yenaly.han1meviewer.ui.component

import android.content.Context
import javax.inject.Inject
import javax.inject.Singleton
import coil3.ImageLoader
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlImageLoader
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaImageLoader
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader
import com.yenaly.han1meviewer.SiteType

object ImageHttp {
    fun dispatcher(): okhttp3.Dispatcher = okhttp3.Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 16
    }
}

@Singleton
class SiteImageLoaders @Inject constructor(
    private val buonduaImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaImageLoader>,
    private val blinkgirlImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlImageLoader>,
    private val hentaiMamaImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader>,
    private val redGifsImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader>,
) {

    fun forSite(site: SiteType?, context: Context): ImageLoader? = when (site) {
        SiteType.BUONDUA -> buonduaImageLoader.get().get(context)
        SiteType.BLINKGIRL -> blinkgirlImageLoader.get().get(context)
        SiteType.HENTAIMAMA -> hentaiMamaImageLoader.get().get(context)
        SiteType.REDGIFS -> redGifsImageLoader.get().get(context)
        else -> site?.let { com.yenaly.han1meviewer.sites.SiteRegistry.imageLoader(it, context) }
    }

    fun forSiteName(site: String, context: Context): ImageLoader? =
        forSite(runCatching { SiteType.valueOf(site) }.getOrNull(), context)
}
