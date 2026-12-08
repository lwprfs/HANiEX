package com.yenaly.han1meviewer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlAlbumRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlHomeRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlSearchRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaAlbumRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaHomeRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaSearchRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerHomeRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerPostRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerSearchRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryHomeRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryPostRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGallerySearchRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserHomeRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserPostRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserSearchRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleHomeRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsHomeRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsHomeRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplaytelePostRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsPostRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsPostRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleSearchRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsSearchRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsSearchRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderHomeRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderPostRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionHomeRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionSearchRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionVideoRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpHomeRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpSearchRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpVideoRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosHomeRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosSearchRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosVideoRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaHomeRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaSearchRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaVideoRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvHomeRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSearchRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvVideoRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirHomeRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryHomeRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirSearchRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberrySearchRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirVideoRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryVideoRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsGifRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsHomeRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsSearchRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoHomeRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoSearchRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoVideoRoute
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavHomeRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavSearchRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavVideoRoute
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiHomeRoute
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiSearchRoute
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiVideoRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterHomeRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterSearchRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterVideoRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeHomeRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeHomeRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeSearchRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeSearchRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeVideoRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeVideoRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidHomeRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostHomeRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostVideoRoute
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaHomeRoute
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaSearchRoute
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaVideoRoute
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockHomeRoute
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockVideoRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruHomeRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruVideoRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidSearchRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidVideoRoute
import com.yenaly.han1meviewer.ui.navigation.main.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.main.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.main.VideoRoute
import com.yenaly.han1meviewer.ui.navigation.site.SiteLibraryRoute
import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import com.yenaly.han1meviewer.ui.navigation.site.SiteSubscriptionRoute
import com.yenaly.han1meviewer.ui.screen.site.supportsSubscriptions

fun siteHomeKey(site: SiteType): NavKey = when (site) {
    SiteType.HANIME, SiteType.JAVCHU -> HomeRoute
    SiteType.MISSAV -> MissAvHomeRoute
    SiteType.HENTAIMAMA -> HentaiMamaHomeRoute
    SiteType.ONAIR -> OnAirHomeRoute
    SiteType.STRAWBERRY -> StrawberryHomeRoute
    SiteType.FAPFOLDER -> FapFolderHomeRoute
    SiteType.SUPJAV -> SupJavHomeRoute
    SiteType.ROUVIDEO -> RouVideoHomeRoute
    SiteType.XHAMSTER -> XHamsterHomeRoute
    SiteType.BUONDUA -> BuonduaHomeRoute
    SiteType.BLINKGIRL -> BlinkgirlHomeRoute
    SiteType.COSPLAYTELE -> CosplayteleHomeRoute
    SiteType.COSPLAYBOOBS -> CosplayboobsHomeRoute
    SiteType.STRAWBERRYFIELDS -> StrawberryFieldsHomeRoute
    SiteType.COSER -> CoserHomeRoute
    SiteType.FULLVIDEOS -> FullVideosHomeRoute
    SiteType.FUCKINGSESSION -> FuckingSessionHomeRoute
    SiteType.HORNYSIMP -> HornySimpHomeRoute
    SiteType.REDGIFS -> RedGifsHomeRoute
    SiteType.XXXTUBE -> XXXTubeHomeRoute
    SiteType.COSPLAYPORNTUBE -> CosplayPornTubeHomeRoute
    SiteType.THOTVID -> ThotvidHomeRoute
    SiteType.JAVMOST -> JavMostHomeRoute
    SiteType.PERVERZIJA -> PerverZijaHomeRoute
    SiteType.JAVDOCK -> JavDockHomeRoute
    SiteType.JAVGURU -> JavGuruHomeRoute
    SiteType.COOMER -> CoomerHomeRoute
    SiteType.LEAKGALLERY -> LeakGalleryHomeRoute
    SiteType.WUMAOBI -> WumaobiHomeRoute
}

fun siteTopLevelKeys(site: SiteType): Set<NavKey> = buildSet {
    add(siteHomeKey(site))
    if (site.supportsSubscriptions()) add(SiteSubscriptionRoute)
    add(SiteLibraryRoute)
    add(SiteProfileRoute)
}

fun SiteType.isHanimeFamily(): Boolean = this == SiteType.HANIME || this == SiteType.JAVCHU

@Composable
fun rememberSiteNavigationState(site: SiteType): NavigationState =
    if (site.isHanimeFamily()) {
        rememberNavigationState(
            topLevelRoutes = setOf(
                HomeRoute,
                com.yenaly.han1meviewer.ui.navigation.main.SubscriptionRoute,
                com.yenaly.han1meviewer.ui.navigation.main.ContentLibraryRoute,
                com.yenaly.han1meviewer.ui.navigation.main.ProfileRoute,
            )
        )
    } else {
        rememberNavigationState(
            startRoute = siteHomeKey(site),
            topLevelRoutes = siteTopLevelKeys(site),
        )
    }

fun siteVideoKey(
    site: SiteType,
    videoCode: String,
    path: String? = null,
    resumePosition: Long = 0L,
    autoPlay: Boolean = false,
): NavKey = when (site) {
    SiteType.HANIME, SiteType.JAVCHU -> VideoRoute(videoCode)
    SiteType.MISSAV -> MissAvVideoRoute(videoCode, path ?: "/en/$videoCode")
    SiteType.HENTAIMAMA -> HentaiMamaVideoRoute(
        videoCode = videoCode,
        path = path?.takeIf { it.isNotBlank() } ?: "/episodes/$videoCode/",
        resumePosition = resumePosition,
    )
    SiteType.ONAIR -> OnAirVideoRoute(videoId = videoCode)
    SiteType.STRAWBERRY -> StrawberryVideoRoute(videoId = videoCode)
    SiteType.FAPFOLDER -> FapFolderPostRoute(slugOrId = path ?: videoCode, autoPlay = autoPlay)
    SiteType.SUPJAV -> SupJavVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.ROUVIDEO -> RouVideoVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.XHAMSTER -> XHamsterVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.BUONDUA -> BuonduaAlbumRoute(videoCode = videoCode)
    SiteType.BLINKGIRL -> BlinkgirlAlbumRoute(videoCode = videoCode)
    SiteType.COSPLAYTELE -> CosplaytelePostRoute(slug = videoCode, resumePosition = resumePosition)
    SiteType.COSPLAYBOOBS -> CosplayboobsPostRoute(slug = videoCode, resumePosition = resumePosition)
    SiteType.STRAWBERRYFIELDS -> StrawberryFieldsPostRoute(slug = videoCode, resumePosition = resumePosition)
    SiteType.COSER -> CoserPostRoute(slug = videoCode, resumePosition = resumePosition)
    SiteType.FULLVIDEOS -> FullVideosVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.FUCKINGSESSION -> FuckingSessionVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.HORNYSIMP -> HornySimpVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.REDGIFS -> RedGifsGifRoute(id = videoCode)
    SiteType.XXXTUBE -> XXXTubeVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.COSPLAYPORNTUBE -> CosplayPornTubeVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.THOTVID -> ThotvidVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.JAVMOST -> JavMostVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.PERVERZIJA -> PerverZijaVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.JAVDOCK -> JavDockVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.JAVGURU -> JavGuruVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
    SiteType.COOMER -> CoomerPostRoute(slug = videoCode, resumePosition = resumePosition)
    SiteType.LEAKGALLERY -> LeakGalleryPostRoute(slug = videoCode, resumePosition = resumePosition)
    SiteType.WUMAOBI -> WumaobiVideoRoute(videoCode = videoCode, resumePosition = resumePosition)
}

fun siteSearchKey(site: SiteType, query: String?): NavKey = when (site) {
    SiteType.HANIME, SiteType.JAVCHU -> SearchRoute(query)
    SiteType.MISSAV -> MissAvSearchRoute(query)
    SiteType.HENTAIMAMA -> HentaiMamaSearchRoute(query)
    SiteType.ONAIR -> OnAirSearchRoute(query = query)
    SiteType.STRAWBERRY -> StrawberrySearchRoute(query = query)
    SiteType.FAPFOLDER -> FapFolderSearchRoute(query = query)
    SiteType.SUPJAV -> SupJavSearchRoute(query = query)
    SiteType.ROUVIDEO -> RouVideoSearchRoute(query = query)
    SiteType.XHAMSTER -> XHamsterSearchRoute(query = query)
    SiteType.BUONDUA -> BuonduaSearchRoute(query = query)
    SiteType.BLINKGIRL -> BlinkgirlSearchRoute(query = query)
    SiteType.COSPLAYTELE -> CosplayteleSearchRoute(query = query)
    SiteType.COSPLAYBOOBS -> CosplayboobsSearchRoute(query = query)
    SiteType.STRAWBERRYFIELDS -> StrawberryFieldsSearchRoute(query = query)
    SiteType.COSER -> CoserSearchRoute(query = query)
    SiteType.FULLVIDEOS -> FullVideosSearchRoute(query = query)
    SiteType.FUCKINGSESSION -> FuckingSessionSearchRoute(query = query)
    SiteType.HORNYSIMP -> HornySimpSearchRoute(query = query)
    SiteType.REDGIFS -> RedGifsSearchRoute(query = query)
    SiteType.XXXTUBE -> XXXTubeSearchRoute(query = query)
    SiteType.COSPLAYPORNTUBE -> CosplayPornTubeSearchRoute(query = query)
    SiteType.THOTVID -> ThotvidSearchRoute(query = query)
    SiteType.JAVMOST -> JavMostSearchRoute(query = query)
    SiteType.PERVERZIJA -> PerverZijaSearchRoute(query = query)
    SiteType.JAVDOCK -> JavDockSearchRoute(query = query)
    SiteType.JAVGURU -> JavGuruSearchRoute(query = query)
    SiteType.COOMER -> CoomerSearchRoute(query = query)
    SiteType.LEAKGALLERY -> LeakGallerySearchRoute(query = query)
    SiteType.WUMAOBI -> WumaobiSearchRoute(query = query)
}
