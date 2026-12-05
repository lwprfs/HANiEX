package com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.entities.JavDockEntityScreen
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.history.JavDockHistoryScreen
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.home.JavDockHomeScreen
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.home.JavDockListScreen
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.search.JavDockSearchScreen
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.settings.JavDockSettingsScreen
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.video.JavDockVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object JavDockHomeRoute : NavKey

@Serializable
object JavDockSettingsHubRoute : NavKey

@Serializable
data class JavDockSearchRoute(val query: String? = null) : NavKey

@Serializable
data class JavDockVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object JavDockHistoryRoute : NavKey

@Serializable
data class JavDockListRoute(val title: String, val path: String) : NavKey

@Serializable
data class JavDockEntityRoute(val kind: String) : NavKey

@Serializable
object JavDockSettingsRoute : NavKey

@Composable
fun JavDockNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<JavDockHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                JavDockHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(JavDockVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(JavDockSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(JavDockHistoryRoute) },
                    onNavigateToEntities = { kind ->
                        navigator.navigateSafely(JavDockEntityRoute(kind.key))
                    },
                )
            }
        }

        screen<JavDockSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<JavDockSettingsRoute> {
            JavDockSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<JavDockSearchRoute> {
            val route = it
            JavDockSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onOpenOtherSite = { request -> activity.confirmCrossSiteOpen(request) },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavDockVideoRoute(code))
                },
            )
        }

        screen<JavDockEntityRoute> {
            val route = it
            JavDockEntityScreen(
                kind = JavDockConstants.EntityKind.fromKey(route.kind),
                onBack = { navigator.goBack() },
                onOpen = { entity ->
                    navigator.navigateSafely(JavDockListRoute(entity.title, entity.listingPath))
                },
            )
        }

        screen<JavDockVideoRoute> {
            val route = it
            JavDockVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavDockVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(JavDockSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(JavDockListRoute(title, path))
                },
            )
        }

        screen<JavDockListRoute> {
            val route = it
            JavDockListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavDockVideoRoute(code))
                },
            )
        }

        screen<JavDockHistoryRoute> {
            JavDockHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavDockVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.JAVDOCK,
            config = { javDockHubConfig(navigator, activity) },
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
