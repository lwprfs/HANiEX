package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.history.CandidShinyHistoryScreen
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home.CandidShinyCategoriesScreen
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home.CandidShinyHomeScreen
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home.CandidShinyListScreen
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.search.CandidShinySearchScreen
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.settings.CandidShinySettingsScreen
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.video.CandidShinyVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object CandidShinyHomeRoute : NavKey

@Serializable
object CandidShinySettingsHubRoute : NavKey

@Serializable
data class CandidShinySearchRoute(val query: String? = null) : NavKey

@Serializable
data class CandidShinyVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object CandidShinyHistoryRoute : NavKey

@Serializable
data class CandidShinyListRoute(val title: String, val path: String) : NavKey

@Serializable
object CandidShinySettingsRoute : NavKey

@Serializable
object CandidShinyCategoriesRoute : NavKey

@Composable
fun CandidShinyNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<CandidShinyHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                CandidShinyHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(CandidShinyVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(CandidShinySearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(CandidShinyHistoryRoute) },
                    onNavigateToCategories = { navigator.navigateSafely(CandidShinyCategoriesRoute) },
                )
            }
        }

        screen<CandidShinySettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<CandidShinySettingsRoute> {
            CandidShinySettingsScreen(onBack = { navigator.goBack() })
        }

        screen<CandidShinySearchRoute> {
            val route = it
            CandidShinySearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CandidShinyVideoRoute(code))
                },
            )
        }

        screen<CandidShinyVideoRoute> {
            val route = it
            CandidShinyVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CandidShinyVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(CandidShinySearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(CandidShinyListRoute(title, path))
                },
            )
        }

        screen<CandidShinyListRoute> {
            val route = it
            CandidShinyListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CandidShinyVideoRoute(code))
                },
            )
        }

        screen<CandidShinyCategoriesRoute> {
            CandidShinyCategoriesScreen(
                onBack = { navigator.goBack() },
                onOpenCategory = { title, path ->
                    navigator.navigateSafely(CandidShinyListRoute(title, path))
                },
            )
        }

        screen<CandidShinyHistoryRoute> {
            CandidShinyHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(CandidShinyVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.CANDIDSHINY,
            config = { candidShinyHubConfig(navigator, activity) },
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
