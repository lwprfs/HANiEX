package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.history.PerverZijaHistoryScreen
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home.PerverZijaBrowseScreen
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home.PerverZijaHomeScreen
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home.PerverZijaListScreen
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.search.PerverZijaSearchScreen
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.settings.PerverZijaSettingsScreen
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.video.PerverZijaVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object PerverZijaHomeRoute : NavKey

@Serializable
object PerverZijaSettingsHubRoute : NavKey

@Serializable
data class PerverZijaSearchRoute(val query: String? = null) : NavKey

@Serializable
data class PerverZijaVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object PerverZijaHistoryRoute : NavKey

@Serializable
data class PerverZijaBrowseRoute(val kind: String) : NavKey

@Serializable
data class PerverZijaListRoute(val title: String, val path: String) : NavKey

@Serializable
object PerverZijaSettingsRoute : NavKey

@Composable
fun PerverZijaNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<PerverZijaHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                PerverZijaHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(PerverZijaVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(PerverZijaSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(PerverZijaHistoryRoute) },
                )
            }
        }

        screen<PerverZijaSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<PerverZijaSettingsRoute> {
            PerverZijaSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<PerverZijaSearchRoute> {
            val route = it
            PerverZijaSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PerverZijaVideoRoute(code))
                },
            )
        }

        screen<PerverZijaVideoRoute> {
            val route = it
            PerverZijaVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PerverZijaVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(PerverZijaSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(PerverZijaListRoute(title, path))
                },
            )
        }

        screen<PerverZijaBrowseRoute> {
            val route = it
            PerverZijaBrowseScreen(
                kindKey = route.kind,
                onBack = { navigator.goBack() },
                onOpenEntity = { title, path ->
                    navigator.navigateSafely(PerverZijaListRoute(title, path))
                },
            )
        }

        screen<PerverZijaListRoute> {
            val route = it
            PerverZijaListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PerverZijaVideoRoute(code))
                },
            )
        }

        screen<PerverZijaHistoryRoute> {
            PerverZijaHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PerverZijaVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.PERVERZIJA,
            config = { perverZijaHubConfig(navigator, activity) },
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
