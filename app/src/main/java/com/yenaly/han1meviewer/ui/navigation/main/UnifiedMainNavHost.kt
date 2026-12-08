package com.yenaly.han1meviewer.ui.navigation.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderNavHost
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlNavHost
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaNavHost
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsNavHost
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
            SiteType.REDGIFS -> {
                RedGifsNavHost(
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
