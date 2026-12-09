package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.history.BestBondageVideosHistoryScreen
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.home.BestBondageVideosHomeScreen
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.home.BestBondageVideosListScreen
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.home.BestBondageVideosTagsScreen
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.search.BestBondageVideosSearchScreen
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.settings.BestBondageVideosSettingsScreen
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.video.BestBondageVideosVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object BestBondageVideosHomeRoute : NavKey

@Serializable
object BestBondageVideosSettingsHubRoute : NavKey

@Serializable
data class BestBondageVideosSearchRoute(val query: String? = null) : NavKey

@Serializable
data class BestBondageVideosVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object BestBondageVideosTagsRoute : NavKey

@Serializable
object BestBondageVideosHistoryRoute : NavKey

@Serializable
data class BestBondageVideosListRoute(val title: String, val path: String) : NavKey

@Serializable
object BestBondageVideosSettingsRoute : NavKey

@Composable
fun BestBondageVideosNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<BestBondageVideosHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                BestBondageVideosHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(BestBondageVideosVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(BestBondageVideosSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(BestBondageVideosHistoryRoute) },
                )
            }
        }

        screen<BestBondageVideosSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<BestBondageVideosSettingsRoute> {
            BestBondageVideosSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<BestBondageVideosSearchRoute> {
            val route = it
            BestBondageVideosSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(BestBondageVideosVideoRoute(code))
                },
            )
        }

        screen<BestBondageVideosVideoRoute> {
            val route = it
            BestBondageVideosVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(BestBondageVideosVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(BestBondageVideosSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(BestBondageVideosListRoute(title, path))
                },
            )
        }

        screen<BestBondageVideosListRoute> {
            val route = it
            BestBondageVideosListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(BestBondageVideosVideoRoute(code))
                },
            )
        }

        screen<BestBondageVideosTagsRoute> {
            BestBondageVideosTagsScreen(
                onBack = { navigator.goBack() },
                onOpenTag = { title, path ->
                    navigator.navigateSafely(BestBondageVideosListRoute(title, path))
                },
            )
        }

        screen<BestBondageVideosHistoryRoute> {
            BestBondageVideosHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(BestBondageVideosVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.BESTBONDAGEVIDEOS,
            config = { bestBondageVideosHubConfig(navigator, activity) },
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
