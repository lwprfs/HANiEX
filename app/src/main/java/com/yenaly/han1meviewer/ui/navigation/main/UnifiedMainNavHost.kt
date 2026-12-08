package com.yenaly.han1meviewer.ui.navigation.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderNavHost
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavNavHost
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoNavHost
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlNavHost
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaNavHost
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleNavHost
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsNavHost
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsNavHost
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerNavHost
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryNavHost
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserNavHost
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosNavHost
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionNavHost
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpNavHost
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsNavHost
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeNavHost
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidNavHost
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostNavHost
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaNavHost
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockNavHost
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruNavHost
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterNavHost
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaNavHost
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvNavHost
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirNavHost
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryNavHost
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.Navigator

@Composable
fun UnifiedMainNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    isLoggedIn: Boolean,
    avatarUrl: String?,
    username: String?,
    currentSite: String,
    onRequireLogin: () -> Unit,
    onSwitchSiteClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    siteChangeKey: Long = 0L,
    railVisible: Boolean = false,
) {
    val siteType = Preferences.siteType

    Log.d("UnifiedMainNavHost", "Current siteType: $siteType, baseUrl: ${Preferences.baseUrl}")

    key(siteChangeKey) {
        when (siteType) {
            SiteType.HANIME, SiteType.JAVCHU -> {
                MainNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    isLoggedIn = isLoggedIn,
                    avatarUrl = avatarUrl,
                    username = username,
                    currentSite = currentSite,
                    onRequireLogin = onRequireLogin,
                    onSwitchSiteClick = onSwitchSiteClick,
                    onLogoutClick = onLogoutClick,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.MISSAV -> {
                MissAvNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.HENTAIMAMA -> {
                HentaiMamaNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.ONAIR -> {
                OnAirNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.STRAWBERRY -> {
                StrawberryNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }

            SiteType.FAPFOLDER -> {
                FapFolderNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.SUPJAV -> {
                SupJavNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.ROUVIDEO -> {
                RouVideoNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.XHAMSTER -> {
                XHamsterNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.BUONDUA -> {
                BuonduaNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.BLINKGIRL -> {
                BlinkgirlNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.COSPLAYTELE -> {
                CosplayteleNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.COSPLAYBOOBS -> {
                CosplayboobsNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.STRAWBERRYFIELDS -> {
                StrawberryFieldsNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.COOMER -> {
                CoomerNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.LEAKGALLERY -> {
                LeakGalleryNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.COSER -> {
                CoserNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.FULLVIDEOS -> {
                FullVideosNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.FUCKINGSESSION -> {
                FuckingSessionNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.HORNYSIMP -> {
                HornySimpNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.REDGIFS -> {
                RedGifsNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.XXXTUBE -> {
                XXXTubeNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.THOTVID -> {
                ThotvidNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.JAVMOST -> {
                JavMostNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.PERVERZIJA -> {
                PerverZijaNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.JAVDOCK -> {
                JavDockNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.JAVGURU -> {
                JavGuruNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            SiteType.WUMAOBI -> {
                com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiNavHost(
                    activity = activity,
                    navigator = navigator,
                    navigationState = navigationState,
                    onDestinationChanged = onDestinationChanged,
                )
            }
            else -> {
                val registryNavHost = com.yenaly.han1meviewer.sites.SiteRegistry.behaviorOf(siteType)?.navHost
                if (registryNavHost != null) {
                    registryNavHost(
                        com.yenaly.han1meviewer.sites.SiteNavHostParams(
                            activity = activity,
                            navigator = navigator,
                            navigationState = navigationState,
                            onDestinationChanged = onDestinationChanged,
                        )
                    )
                }
            }
        }
    }
}
