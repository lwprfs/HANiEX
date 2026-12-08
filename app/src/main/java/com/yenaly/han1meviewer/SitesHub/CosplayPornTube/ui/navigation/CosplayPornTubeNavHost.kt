package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation

import com.yenaly.han1meviewer.ui.navigation.settings.SettingsRedirect
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.SiteNavDisplay
import com.yenaly.han1meviewer.ui.navigation.screen
import com.yenaly.han1meviewer.ui.navigation.settings.globalSettingsEntries
import com.yenaly.han1meviewer.ui.screen.site.siteHubEntries

import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import com.yenaly.han1meviewer.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.history.CosplayPornTubeHistoryScreen
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.home.CosplayPornTubeHomeScreen
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.home.CosplayPornTubeListScreen
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.search.CosplayPornTubeSearchScreen
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.settings.CosplayPornTubeSettingsScreen
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.video.CosplayPornTubeVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object CosplayPornTubeHomeRoute : NavKey

@Serializable
object CosplayPornTubeSettingsHubRoute : NavKey

@Serializable
data class CosplayPornTubeSearchRoute(val query: String? = null) : NavKey

@Serializable
data class CosplayPornTubeVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object CosplayPornTubeHistoryRoute : NavKey

@Serializable
data class CosplayPornTubeListRoute(val title: String, val path: String) : NavKey

@Serializable
object CosplayPornTubeSettingsRoute : NavKey

@Composable
fun CosplayPornTubeNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<CosplayPornTubeHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                CosplayPornTubeHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(CosplayPornTubeVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(CosplayPornTubeSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(CosplayPornTubeHistoryRoute) },
                )
            }
        }

        screen<CosplayPornTubeSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<CosplayPornTubeSettingsRoute> {
            CosplayPornTubeSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<CosplayPornTubeSearchRoute> {
            val route = it
            CosplayPornTubeSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CosplayPornTubeVideoRoute(code))
                },
            )
        }

        screen<CosplayPornTubeVideoRoute> {
            val route = it
            CosplayPornTubeVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CosplayPornTubeVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(CosplayPornTubeSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(CosplayPornTubeListRoute(title, path))
                },
            )
        }

        screen<CosplayPornTubeListRoute> {
            val route = it
            CosplayPornTubeListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CosplayPornTubeVideoRoute(code))
                },
            )
        }

        screen<CosplayPornTubeHistoryRoute> {
            CosplayPornTubeHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CosplayPornTubeVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.COSPLAYPORNTUBE,
            config = { cosplayPornTubeHubConfig(navigator, activity) },
        )

        globalSettingsEntries(
            activity = activity,
            navigator = navigator,
            homeFallback = SiteProfileRoute,
        )
    }

    SiteNavDisplay(
        navigator = navigator,
        navigationState = navigationState,
        entryProvider = entryProvider,
        modifier = modifier,
    )
}
