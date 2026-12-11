package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.history.CamCapsHistoryScreen
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.home.CamCapsCategoriesScreen
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.home.CamCapsHomeScreen
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.home.CamCapsListScreen
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.search.CamCapsSearchScreen
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.settings.CamCapsSettingsScreen
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.video.CamCapsVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object CamCapsHomeRoute : NavKey

@Serializable
object CamCapsSettingsHubRoute : NavKey

@Serializable
data class CamCapsSearchRoute(val query: String? = null) : NavKey

@Serializable
data class CamCapsVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object CamCapsHistoryRoute : NavKey

@Serializable
data class CamCapsListRoute(val title: String, val path: String) : NavKey

@Serializable
object CamCapsSettingsRoute : NavKey

@Serializable
object CamCapsCategoriesRoute : NavKey

@Composable
fun CamCapsNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<CamCapsHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                CamCapsHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(CamCapsVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(CamCapsSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(CamCapsHistoryRoute) },
                    onNavigateToCategories = { navigator.navigateSafely(CamCapsCategoriesRoute) },
                )
            }
        }

        screen<CamCapsSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<CamCapsSettingsRoute> {
            CamCapsSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<CamCapsSearchRoute> {
            val route = it
            CamCapsSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CamCapsVideoRoute(code))
                },
            )
        }

        screen<CamCapsVideoRoute> {
            val route = it
            CamCapsVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CamCapsVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(CamCapsSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(CamCapsListRoute(title, path))
                },
            )
        }

        screen<CamCapsListRoute> {
            val route = it
            CamCapsListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CamCapsVideoRoute(code))
                },
            )
        }

        screen<CamCapsCategoriesRoute> {
            CamCapsCategoriesScreen(
                onBack = { navigator.goBack() },
                onOpenCategory = { title, path ->
                    navigator.navigateSafely(CamCapsListRoute(title, path))
                },
            )
        }

        screen<CamCapsHistoryRoute> {
            CamCapsHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CamCapsVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.CAMCAPS,
            config = { camCapsHubConfig(navigator, activity) },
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
