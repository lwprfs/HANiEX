package com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation

import com.yenaly.han1meviewer.SitesHub.PornOne.ui.shorts.PornOneShortsScreen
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
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.entities.PornOneEntityScreen
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.history.PornOneHistoryScreen
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneHomeScreen
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneListScreen
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.search.PornOneSearchScreen
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.settings.PornOneSettingsScreen
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.video.PornOneVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object PornOneHomeRoute : NavKey

@Serializable
object PornOneSettingsHubRoute : NavKey

@Serializable
data class PornOneSearchRoute(val query: String? = null) : NavKey

@Serializable
data class PornOneVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object PornOneHistoryRoute : NavKey

@Serializable
object PornOneShortsRoute : NavKey

@Serializable
data class PornOneListRoute(val title: String, val path: String) : NavKey

@Serializable
data class PornOneEntityRoute(val kind: String) : NavKey

@Serializable
object PornOneSettingsRoute : NavKey

@Composable
fun PornOneNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<PornOneHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                PornOneHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(PornOneVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(PornOneSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(PornOneHistoryRoute) },
                    onNavigateToShorts = { navigator.navigateSafely(PornOneShortsRoute) },
                    onNavigateToEntities = { kind ->
                        navigator.navigateSafely(PornOneEntityRoute(kind.key))
                    },
                )
            }
        }

        screen<PornOneSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<PornOneSettingsRoute> {
            PornOneSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<PornOneSearchRoute> {
            val route = it
            PornOneSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornOneVideoRoute(code))
                },
            )
        }

        screen<PornOneShortsRoute> {
            PornOneShortsScreen(onBack = { navigator.goBack() })
        }

        screen<PornOneEntityRoute> {
            val route = it
            PornOneEntityScreen(
                kind = PornOneConstants.EntityKind.fromKey(route.kind),
                onBack = { navigator.goBack() },
                onOpen = { entity ->
                    navigator.navigateSafely(PornOneListRoute(entity.title, entity.listingPath))
                },
            )
        }

        screen<PornOneVideoRoute> {
            val route = it
            PornOneVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornOneVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(PornOneSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(PornOneListRoute(title, path))
                },
            )
        }

        screen<PornOneListRoute> {
            val route = it
            PornOneListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornOneVideoRoute(code))
                },
            )
        }

        screen<PornOneHistoryRoute> {
            PornOneHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornOneVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.PORNONE,
            config = { pornOneHubConfig(navigator, activity) },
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
