package com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation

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
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.album.XFetishAlbumScreen
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.entities.XFetishEntityScreen
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.history.XFetishHistoryScreen
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.home.XFetishHomeScreen
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.home.XFetishListScreen
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.search.XFetishSearchScreen
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.settings.XFetishSettingsScreen
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.video.XFetishVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object XFetishHomeRoute : NavKey

@Serializable
object XFetishSettingsHubRoute : NavKey

@Serializable
data class XFetishSearchRoute(val query: String? = null) : NavKey

@Serializable
data class XFetishVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object XFetishHistoryRoute : NavKey

@Serializable
data class XFetishListRoute(val title: String, val path: String) : NavKey

@Serializable
data class XFetishEntityRoute(val kind: String) : NavKey

@Serializable
data class XFetishAlbumRoute(val code: String) : NavKey

@Serializable
object XFetishSettingsRoute : NavKey

@Composable
fun XFetishNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<XFetishHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                XFetishHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(XFetishVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(XFetishSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(XFetishHistoryRoute) },
                    onNavigateToEntities = { kind ->
                        navigator.navigateSafely(XFetishEntityRoute(kind.key))
                    },
                )
            }
        }

        screen<XFetishSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<XFetishSettingsRoute> {
            XFetishSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<XFetishSearchRoute> {
            val route = it
            XFetishSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XFetishVideoRoute(code))
                },
            )
        }

        screen<XFetishEntityRoute> {
            val route = it
            XFetishEntityScreen(
                kind = XFetishConstants.EntityKind.fromKey(route.kind),
                onBack = { navigator.goBack() },
                onOpen = { entity ->
                    val album = entity.albumCode
                    if (album != null) {
                        navigator.navigateSafely(XFetishAlbumRoute(album))
                    } else {
                        navigator.navigateSafely(XFetishListRoute(entity.title, entity.listingPath))
                    }
                },
            )
        }

        screen<XFetishAlbumRoute> {
            val route = it
            XFetishAlbumScreen(
                code = route.code,
                onBack = { navigator.goBack() },
                onOpenAlbum = { code -> navigator.navigateSafely(XFetishAlbumRoute(code)) },
                onOpenList = { title, path ->
                    navigator.navigateSafely(XFetishListRoute(title, path))
                },
                onSearch = { query -> navigator.navigateSafely(XFetishSearchRoute(query)) },
            )
        }

        screen<XFetishVideoRoute> {
            val route = it
            XFetishVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XFetishVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(XFetishSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(XFetishListRoute(title, path))
                },
            )
        }

        screen<XFetishListRoute> {
            val route = it
            XFetishListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XFetishVideoRoute(code))
                },
            )
        }

        screen<XFetishHistoryRoute> {
            XFetishHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XFetishVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.XFETISH,
            config = { xfetishHubConfig(navigator, activity) },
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
