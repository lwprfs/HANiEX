package com.yenaly.han1meviewer.SitesHub.RouVideo.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoNetwork
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.library.RouVideoLibraryTab
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoAccountRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoHistoryRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoHomeRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoLibraryRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoNavHost
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoSearchRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection
import com.yenaly.han1meviewer.util.applicationContext

/** Site data and behaviour of RouVideo, contributed to the registry by `RouVideoModule`. */
object RouVideoDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.ROUVIDEO,
        catalogKey = "rou_video",
        displayName = applicationContext.getString(R.string.site_rouvideo_name),
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_rouvideo,
        descriptionRes = R.string.site_rouvideo_description,
        accentColor = Color(0xFFE53935),
        defaultUrls = listOf("https://rou.video"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "RouVideo",
        checkInKey = "rouvideo",
        downloadGroupName = "rou.video",
        playlistLongPress = true,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = true,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        supportsSubscriptions = true,
        usesPagesTab = false,
    )

    fun create(
        imageLoader: dagger.Lazy<RouVideoImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = RouVideoHomeRoute,
            videoRoute = { videoCode, resumePosition -> RouVideoVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> RouVideoSearchRoute(query = query) },
            navHost = { p ->
                RouVideoNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                val home = d.home
                val checkIn = d.checkIn
                val browse = d.browseTitle
                val library = d.libraryTitle
                val account = d.accountTitle
                val loggedIn = d.loggedIn
                val context = d.context
                val history = d.historyIcon
                fun str(res: Int) = d.str(res)
                fun entry(title: String, icon: Int, route: androidx.navigation3.runtime.NavKey) = d.entry(title, icon, route)
                fun gatedEntry(
                    title: String,
                    icon: Int,
                    route: androidx.navigation3.runtime.NavKey,
                    signedIn: Boolean,
                    loginRoute: androidx.navigation3.runtime.NavKey,
                ) = com.yenaly.han1meviewer.ui.screen.main.SiteDrawerEntry(title, icon, locked = !signedIn) { nav ->
                    nav.navigateSafely(if (signedIn) route else loginRoute)
                }
        listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, RouVideoSearchRoute()),
                    entry(str(R.string.rouvideo_categories), R.drawable.ic_drawer_category, RouVideoCategoriesRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, RouVideoHistoryRoute),
                    gatedEntry(str(R.string.rouvideo_my_follows), R.drawable.ic_subscribtion, RouVideoLibraryRoute(RouVideoLibraryTab.FOLLOWS.name), loggedIn, RouVideoAccountRoute),
                    gatedEntry(str(R.string.rouvideo_my_favorites), R.drawable.ic_baseline_favorite_24, RouVideoLibraryRoute(RouVideoLibraryTab.FAVORITES.name), loggedIn, RouVideoAccountRoute),
                    gatedEntry(str(R.string.rouvideo_online_watch_history), history, RouVideoLibraryRoute(RouVideoLibraryTab.HISTORY.name), loggedIn, RouVideoAccountRoute),
                ),
            ),
        )
            },
            rebuildNetwork = { RouVideoNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            history = history,
            downloads = SiteDownloadBehavior(
client = { RouVideoNetwork.get().sharedOkHttpClient },
headers = { code ->
mapOf(
                "Referer" to com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants.REFERER,
                "Origin" to com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants.ORIGIN,
            )
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoRepo.instance()
                    .detail(code).getOrThrow()
                SiteStream(
                    com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
                        .absolute(detail.streamPath),
                    "", detail.displayTitle, detail.coverUrl,
                )
            
},
            ),
        ),
    )
}
