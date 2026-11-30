package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation

import com.yenaly.han1meviewer.ui.navigation.settings.SettingsRedirect
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.SiteNavDisplay
import com.yenaly.han1meviewer.ui.navigation.screen
import com.yenaly.han1meviewer.ui.navigation.settings.globalSettingsEntries
import com.yenaly.han1meviewer.ui.screen.site.siteHubEntries

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTerm
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.history.CosplayboobsHistoryScreen
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.home.CosplayboobsHomeScreen
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsListScreen
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.post.CosplayboobsPhotosScreen
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.post.CosplayboobsPostScreen
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.search.CosplayboobsSearchScreen
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.settings.CosplayboobsSettingsScreen
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object CosplayboobsHomeRoute : NavKey

@Serializable
object CosplayboobsSettingsHubRoute : NavKey

@Serializable
data class CosplayboobsSearchRoute(val query: String? = null) : NavKey

@Serializable
data class CosplayboobsPostRoute(val slug: String, val resumePosition: Long = 0L) : NavKey

@Serializable
data class CosplayboobsPhotosRoute(val slug: String) : NavKey

@Serializable
data class CosplayboobsListRoute(
    val path: String,
    val title: String,
    val collectTerms: Boolean = false,
) : NavKey

@Serializable
object CosplayboobsHistoryRoute : NavKey

@Serializable
object CosplayboobsSettingsRoute : NavKey

fun CosplayboobsTerm.toListRoute() = CosplayboobsListRoute(path = path, title = name)

@Composable
fun CosplayboobsNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val openPost: (String) -> Unit = { navigator.navigateSafely(CosplayboobsPostRoute(it)) }
    val openTerm: (CosplayboobsTerm) -> Unit = { navigator.navigateSafely(it.toListRoute()) }

    val entryProvider = entryProvider<NavKey> {
        screen<CosplayboobsHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                CosplayboobsHomeScreen(
                    onNavigateToPost = openPost,
                    onNavigateToSearch = { navigator.navigateSafely(CosplayboobsSearchRoute(it)) },
                    onNavigateToHistory = { navigator.navigateSafely(CosplayboobsHistoryRoute) },
                    onNavigateToTerm = openTerm,
                )
            }
        }

        screen<CosplayboobsSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<CosplayboobsSettingsRoute> {
            CosplayboobsSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<CosplayboobsSearchRoute> {
            val route = it
            CosplayboobsSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToPost = openPost,
                onNavigateToTerm = openTerm,
            )
        }

        screen<CosplayboobsListRoute> {
            val route = it
            CosplayboobsListScreen(
                path = route.path,
                title = route.title,
                collectTerms = route.collectTerms,
                onBack = { navigator.goBack() },
                onNavigateToPost = openPost,
                onNavigateToTerm = openTerm,
            )
        }

        screen<CosplayboobsPostRoute> {
            val route = it
            CosplayboobsPostScreen(
                slug = route.slug,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToPost = openPost,
                onNavigateToTerm = openTerm,
                onOpenPhotos = { navigator.navigateSafely(CosplayboobsPhotosRoute(route.slug)) },
            )
        }

        screen<CosplayboobsPhotosRoute> {
            val route = it
            CosplayboobsPhotosScreen(
                slug = route.slug,
                onBack = { navigator.goBack() },
            )
        }

        screen<CosplayboobsHistoryRoute> {
            CosplayboobsHistoryScreen(
                onNavigateToPost = openPost,
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.COSPLAYBOOBS,
            config = { cosplayboobsHubConfig(navigator, activity) },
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
