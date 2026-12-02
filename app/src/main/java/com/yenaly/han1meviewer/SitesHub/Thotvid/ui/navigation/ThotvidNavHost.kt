package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.entities.ThotvidEntityScreen
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.history.ThotvidHistoryScreen
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidHomeScreen
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidListScreen
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.search.ThotvidSearchScreen
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.settings.ThotvidSettingsScreen
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.video.ThotvidVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object ThotvidHomeRoute : NavKey

@Serializable
object ThotvidSettingsHubRoute : NavKey

@Serializable
data class ThotvidSearchRoute(val query: String? = null) : NavKey

@Serializable
data class ThotvidVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object ThotvidHistoryRoute : NavKey

@Serializable
data class ThotvidListRoute(val title: String, val path: String) : NavKey

@Serializable
data class ThotvidEntityRoute(val kind: String) : NavKey

@Serializable
object ThotvidSettingsRoute : NavKey

@Composable
fun ThotvidNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<ThotvidHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                ThotvidHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(ThotvidVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(ThotvidSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(ThotvidHistoryRoute) },
                    onNavigateToEntities = { kind ->
                        navigator.navigateSafely(ThotvidEntityRoute(kind.key))
                    },
                )
            }
        }

        screen<ThotvidSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<ThotvidSettingsRoute> {
            ThotvidSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<ThotvidSearchRoute> {
            val route = it
            ThotvidSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(ThotvidVideoRoute(code))
                },
            )
        }

        screen<ThotvidEntityRoute> {
            val route = it
            ThotvidEntityScreen(
                kind = ThotvidConstants.EntityKind.fromKey(route.kind),
                onBack = { navigator.goBack() },
                onOpen = { entity ->
                    navigator.navigateSafely(ThotvidListRoute(entity.title, entity.listingPath))
                },
            )
        }

        screen<ThotvidVideoRoute> {
            val route = it
            ThotvidVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(ThotvidVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(ThotvidSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(ThotvidListRoute(title, path))
                },
            )
        }

        screen<ThotvidListRoute> {
            val route = it
            ThotvidListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(ThotvidVideoRoute(code))
                },
            )
        }

        screen<ThotvidHistoryRoute> {
            ThotvidHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(ThotvidVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.THOTVID,
            config = { thotvidHubConfig(navigator, activity) },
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
