package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.browse.JavGuruIndexScreen
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.history.JavGuruHistoryScreen
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.home.JavGuruHomeScreen
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.home.JavGuruListScreen
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.search.JavGuruSearchScreen
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.settings.JavGuruSettingsScreen
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.video.JavGuruVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object JavGuruHomeRoute : NavKey

@Serializable
object JavGuruSettingsHubRoute : NavKey

@Serializable
data class JavGuruSearchRoute(val query: String? = null) : NavKey

@Serializable
data class JavGuruVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
data class JavGuruListRoute(val title: String, val type: String, val group: String) : NavKey

@Serializable
data class JavGuruIndexRoute(val title: String, val path: String, val type: String) : NavKey

@Serializable
object JavGuruHistoryRoute : NavKey

@Serializable
object JavGuruSettingsRoute : NavKey

@Composable
fun JavGuruNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<JavGuruHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                JavGuruHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(JavGuruVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(JavGuruSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(JavGuruHistoryRoute) },
                )
            }
        }

        screen<JavGuruSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<JavGuruSettingsRoute> {
            JavGuruSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<JavGuruSearchRoute> {
            val route = it
            JavGuruSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onOpenOtherSite = { request -> activity.confirmCrossSiteOpen(request) },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavGuruVideoRoute(code))
                },
            )
        }

        screen<JavGuruVideoRoute> {
            val route = it
            JavGuruVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavGuruVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(JavGuruSearchRoute(query))
                },
                onNavigateToList = { title, type, group ->
                    navigator.navigateSafely(JavGuruListRoute(title, type, group))
                },
            )
        }

        screen<JavGuruListRoute> {
            val route = it
            JavGuruListScreen(
                title = route.title,
                type = route.type,
                group = route.group,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavGuruVideoRoute(code))
                },
            )
        }

        screen<JavGuruIndexRoute> {
            val route = it
            JavGuruIndexScreen(
                title = route.title,
                path = route.path,
                type = route.type,
                onBack = { navigator.goBack() },
                onOpenEntity = { title, type, group ->
                    navigator.navigateSafely(JavGuruListRoute(title, type, group))
                },
            )
        }

        screen<JavGuruHistoryRoute> {
            JavGuruHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavGuruVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.JAVGURU,
            config = { javGuruHubConfig(navigator, activity) },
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
