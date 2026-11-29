package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsTerm
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.history.StrawberryFieldsHistoryScreen
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.home.StrawberryFieldsHomeScreen
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list.StrawberryFieldsListScreen
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.post.StrawberryFieldsPhotosScreen
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.post.StrawberryFieldsPostScreen
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.search.StrawberryFieldsSearchScreen
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.settings.StrawberryFieldsSettingsScreen
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object StrawberryFieldsHomeRoute : NavKey

@Serializable
object StrawberryFieldsSettingsHubRoute : NavKey

@Serializable
data class StrawberryFieldsSearchRoute(val query: String? = null) : NavKey

@Serializable
data class StrawberryFieldsPostRoute(val slug: String, val resumePosition: Long = 0L) : NavKey

@Serializable
data class StrawberryFieldsPhotosRoute(val slug: String) : NavKey

@Serializable
data class StrawberryFieldsListRoute(
    val path: String,
    val title: String,
) : NavKey

@Serializable
object StrawberryFieldsHistoryRoute : NavKey

@Serializable
object StrawberryFieldsSettingsRoute : NavKey

fun StrawberryFieldsTerm.toListRoute() = StrawberryFieldsListRoute(path = path, title = name)

@Composable
fun StrawberryFieldsNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    // Model cards open a listing, everything else opens a post.
    val openPost: (String) -> Unit = { slug ->
        if (slug.startsWith(StrawberryFieldsConstants.PREFIX_MODEL)) {
            navigator.navigateSafely(
                StrawberryFieldsListRoute(
                    path = StrawberryFieldsConstants.modelPath(slug.removePrefix(StrawberryFieldsConstants.PREFIX_MODEL)),
                    title = StrawberryFieldsConstants.titleFromSlug(slug),
                ),
            )
        } else {
            navigator.navigateSafely(StrawberryFieldsPostRoute(slug))
        }
    }
    val openTerm: (StrawberryFieldsTerm) -> Unit = { navigator.navigateSafely(it.toListRoute()) }

    val entryProvider = entryProvider<NavKey> {
        screen<StrawberryFieldsHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                StrawberryFieldsHomeScreen(
                    onNavigateToPost = openPost,
                    onNavigateToSearch = { navigator.navigateSafely(StrawberryFieldsSearchRoute(it)) },
                    onNavigateToHistory = { navigator.navigateSafely(StrawberryFieldsHistoryRoute) },
                )
            }
        }

        screen<StrawberryFieldsSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<StrawberryFieldsSettingsRoute> {
            StrawberryFieldsSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<StrawberryFieldsSearchRoute> {
            val route = it
            StrawberryFieldsSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToPost = openPost,
            )
        }

        screen<StrawberryFieldsListRoute> {
            val route = it
            StrawberryFieldsListScreen(
                path = route.path,
                title = route.title,
                onBack = { navigator.goBack() },
                onNavigateToPost = openPost,
            )
        }

        screen<StrawberryFieldsPostRoute> {
            val route = it
            StrawberryFieldsPostScreen(
                slug = route.slug,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToPost = openPost,
                onNavigateToTerm = openTerm,
                onOpenPhotos = { navigator.navigateSafely(StrawberryFieldsPhotosRoute(route.slug)) },
            )
        }

        screen<StrawberryFieldsPhotosRoute> {
            val route = it
            StrawberryFieldsPhotosScreen(
                slug = route.slug,
                onBack = { navigator.goBack() },
            )
        }

        screen<StrawberryFieldsHistoryRoute> {
            StrawberryFieldsHistoryScreen(
                onNavigateToPost = openPost,
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.STRAWBERRYFIELDS,
            config = { strawberryFieldsHubConfig(navigator, activity) },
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
