package com.yenaly.han1meviewer.ui.component

import android.content.Context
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
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavImageLoader
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterImageLoader

object ImageHttp {
    fun dispatcher(): okhttp3.Dispatcher = okhttp3.Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 16
    }
}

object SiteImageLoaders {

    fun forSite(site: SiteType?, context: Context): ImageLoader? = when (site) {
        SiteType.BUONDUA -> BuonduaImageLoader.get(context)
        SiteType.BLINKGIRL -> BlinkgirlImageLoader.get(context)
        SiteType.COSPLAYTELE -> CosplayteleImageLoader.get(context)
        SiteType.COSPLAYBOOBS -> CosplayboobsImageLoader.get(context)
        SiteType.STRAWBERRYFIELDS -> StrawberryFieldsImageLoader.get(context)
        SiteType.COSER -> CoserImageLoader.get(context)
        SiteType.COOMER -> CoomerImageLoader.get(context)
        SiteType.LEAKGALLERY -> LeakGalleryImageLoader.get(context)
        SiteType.XHAMSTER -> XHamsterImageLoader.get(context)
        SiteType.HENTAIMAMA -> HentaiMamaImageLoader.get(context)
        SiteType.ROUVIDEO -> RouVideoImageLoader.get(context)
        SiteType.SUPJAV -> SupJavImageLoader.get(context)
        SiteType.FULLVIDEOS -> FullVideosImageLoader.get(context)
        SiteType.FUCKINGSESSION -> FuckingSessionImageLoader.get(context)
        SiteType.HORNYSIMP -> HornySimpImageLoader.get(context)
        SiteType.REDGIFS -> com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader.get(context)
        SiteType.XXXTUBE -> com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeImageLoader.get(context)
        SiteType.THOTVID -> com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidImageLoader.get(context)
        SiteType.JAVMOST -> com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostImageLoader.get(context)
        SiteType.PERVERZIJA -> com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaImageLoader.get(context)
        SiteType.JAVDOCK -> com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockImageLoader.get(context)
        SiteType.JAVGURU -> com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruImageLoader.get(context)
        SiteType.WUMAOBI -> com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiImageLoader.get(context)
        else -> null
    }

    fun forSiteName(site: String, context: Context): ImageLoader? =
        forSite(runCatching { SiteType.valueOf(site) }.getOrNull(), context)
}
