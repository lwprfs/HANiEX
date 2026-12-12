package com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.history.AzNudeHistoryScreen
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.home.AzNudeCategoriesScreen
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.home.AzNudeHomeScreen
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.home.AzNudeListScreen
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.search.AzNudeSearchScreen
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.settings.AzNudeSettingsScreen
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.video.AzNudeVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object AzNudeHomeRoute : NavKey

@Serializable
object AzNudeSettingsHubRoute : NavKey

@Serializable
data class AzNudeSearchRoute(val query: String? = null) : NavKey

@Serializable
data class AzNudeVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object AzNudeHistoryRoute : NavKey

@Serializable
data class AzNudeListRoute(val title: String, val path: String) : NavKey

@Serializable
object AzNudeSettingsRoute : NavKey

@Serializable
object AzNudeCategoriesRoute : NavKey

@Composable
fun AzNudeNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<AzNudeHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                AzNudeHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(AzNudeVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(AzNudeSearchRoute(query))
                    },
                    onNavigateToEntity = { title, path ->
                        navigator.navigateSafely(AzNudeListRoute(title, path))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(AzNudeHistoryRoute) },
                    onNavigateToCategories = { navigator.navigateSafely(AzNudeCategoriesRoute) },
                )
            }
        }

        screen<AzNudeSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<AzNudeSettingsRoute> {
            AzNudeSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<AzNudeSearchRoute> {
            val route = it
            AzNudeSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(AzNudeVideoRoute(code))
                },
                onNavigateToEntity = { title, path ->
                    navigator.navigateSafely(AzNudeListRoute(title, path))
                },
            )
        }

        screen<AzNudeVideoRoute> {
            val route = it
            AzNudeVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(AzNudeVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(AzNudeSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(AzNudeListRoute(title, path))
                },
            )
        }

        screen<AzNudeListRoute> {
            val route = it
            AzNudeListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(AzNudeVideoRoute(code))
                },
                onNavigateToEntity = { title, path ->
                    navigator.navigateSafely(AzNudeListRoute(title, path))
                },
            )
        }

        screen<AzNudeCategoriesRoute> {
            AzNudeCategoriesScreen(
                onBack = { navigator.goBack() },
                onOpenCategory = { title, path ->
                    navigator.navigateSafely(AzNudeListRoute(title, path))
                },
            )
        }

        screen<AzNudeHistoryRoute> {
            AzNudeHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(AzNudeVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.AZNUDE,
            config = { azNudeHubConfig(navigator, activity) },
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
