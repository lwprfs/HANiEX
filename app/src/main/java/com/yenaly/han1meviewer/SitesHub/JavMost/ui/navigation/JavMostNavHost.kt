package com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.history.JavMostHistoryScreen
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.home.JavMostHomeScreen
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.home.JavMostListScreen
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.search.JavMostSearchScreen
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.settings.JavMostSettingsScreen
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.video.JavMostVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object JavMostHomeRoute : NavKey

@Serializable
object JavMostSettingsHubRoute : NavKey

@Serializable
data class JavMostSearchRoute(val query: String? = null) : NavKey

@Serializable
data class JavMostVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
data class JavMostListRoute(val title: String, val type: String, val group: String) : NavKey

@Serializable
object JavMostHistoryRoute : NavKey

@Serializable
object JavMostSettingsRoute : NavKey

@Composable
fun JavMostNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<JavMostHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                JavMostHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(JavMostVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(JavMostSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(JavMostHistoryRoute) },
                )
            }
        }

        screen<JavMostSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<JavMostSettingsRoute> {
            JavMostSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<JavMostSearchRoute> {
            val route = it
            JavMostSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onOpenOtherSite = { request -> activity.confirmCrossSiteOpen(request) },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavMostVideoRoute(code))
                },
            )
        }

        screen<JavMostVideoRoute> {
            val route = it
            JavMostVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavMostVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(JavMostSearchRoute(query))
                },
                onNavigateToList = { title, type, group ->
                    navigator.navigateSafely(JavMostListRoute(title, type, group))
                },
            )
        }

        screen<JavMostListRoute> {
            val route = it
            JavMostListScreen(
                title = route.title,
                type = route.type,
                group = route.group,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavMostVideoRoute(code))
                },
            )
        }

        screen<JavMostHistoryRoute> {
            JavMostHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(JavMostVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.JAVMOST,
            config = { javMostHubConfig(navigator, activity) },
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
