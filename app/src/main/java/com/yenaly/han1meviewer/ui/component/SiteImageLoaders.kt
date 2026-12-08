package com.yenaly.han1meviewer.ui.component

import android.content.Context
import javax.inject.Inject
import javax.inject.Singleton
import coil3.ImageLoader
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlImageLoader
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerImageLoader
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryImageLoader
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserImageLoader
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoImageLoader
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosImageLoader
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionImageLoader
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpImageLoader
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeImageLoader
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeImageLoader
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavImageLoader
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterImageLoader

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
    private val cosplayteleImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleImageLoader>,
    private val cosplayboobsImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader>,
    private val strawberryFieldsImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader>,
    private val coserImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Coser.common.CoserImageLoader>,
    private val coomerImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerImageLoader>,
    private val leakGalleryImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryImageLoader>,
    private val xHamsterImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterImageLoader>,
    private val hentaiMamaImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader>,
    private val rouVideoImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoImageLoader>,
    private val supJavImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavImageLoader>,
    private val fullVideosImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosImageLoader>,
    private val fuckingSessionImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionImageLoader>,
    private val hornySimpImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpImageLoader>,
    private val redGifsImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader>,
    private val xXXTubeImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeImageLoader>,
    private val cosplayPornTubeImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeImageLoader>,
    private val thotvidImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidImageLoader>,
    private val javMostImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostImageLoader>,
    private val perverZijaImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaImageLoader>,
    private val javDockImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockImageLoader>,
    private val javGuruImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruImageLoader>,
    private val wumaobiImageLoader: dagger.Lazy<com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiImageLoader>,
) {

    fun forSite(site: SiteType?, context: Context): ImageLoader? = when (site) {
        SiteType.BUONDUA -> buonduaImageLoader.get().get(context)
        SiteType.BLINKGIRL -> blinkgirlImageLoader.get().get(context)
        SiteType.COSPLAYTELE -> cosplayteleImageLoader.get().get(context)
        SiteType.COSPLAYBOOBS -> cosplayboobsImageLoader.get().get(context)
        SiteType.STRAWBERRYFIELDS -> strawberryFieldsImageLoader.get().get(context)
        SiteType.COSER -> coserImageLoader.get().get(context)
        SiteType.COOMER -> coomerImageLoader.get().get(context)
        SiteType.LEAKGALLERY -> leakGalleryImageLoader.get().get(context)
        SiteType.XHAMSTER -> xHamsterImageLoader.get().get(context)
        SiteType.HENTAIMAMA -> hentaiMamaImageLoader.get().get(context)
        SiteType.ROUVIDEO -> rouVideoImageLoader.get().get(context)
        SiteType.SUPJAV -> supJavImageLoader.get().get(context)
        SiteType.FULLVIDEOS -> fullVideosImageLoader.get().get(context)
        SiteType.FUCKINGSESSION -> fuckingSessionImageLoader.get().get(context)
        SiteType.HORNYSIMP -> hornySimpImageLoader.get().get(context)
        SiteType.REDGIFS -> redGifsImageLoader.get().get(context)
        SiteType.XXXTUBE -> xXXTubeImageLoader.get().get(context)
        SiteType.COSPLAYPORNTUBE -> cosplayPornTubeImageLoader.get().get(context)
        SiteType.THOTVID -> thotvidImageLoader.get().get(context)
        SiteType.JAVMOST -> javMostImageLoader.get().get(context)
        SiteType.PERVERZIJA -> perverZijaImageLoader.get().get(context)
        SiteType.JAVDOCK -> javDockImageLoader.get().get(context)
        SiteType.JAVGURU -> javGuruImageLoader.get().get(context)
        SiteType.WUMAOBI -> wumaobiImageLoader.get().get(context)
        else -> null
    }

    fun forSiteName(site: String, context: Context): ImageLoader? =
        forSite(runCatching { SiteType.valueOf(site) }.getOrNull(), context)
}
