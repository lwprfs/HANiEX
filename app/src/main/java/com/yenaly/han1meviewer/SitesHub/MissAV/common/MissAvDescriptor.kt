package com.yenaly.han1meviewer.SitesHub.MissAV.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetwork
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvHistoryRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvHomeRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvLoginRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvNavHost
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvPlaylistsRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSavedRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSearchRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSiteHistoryRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of MissAV, contributed to the registry by `MissAVModule`. */
object MissAvDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.MISSAV,
        displayName = "MissAV",
        category = SiteCategory.JAV,
        logoRes = R.drawable.s_switch_missav,
        descriptionRes = R.string.site_jav_streaming_platform,
        accentColor = Color(0xFF1E88E5),
        defaultUrls = listOf("https://missav.ws/", "https://missav.live/", "https://missav.ai/"),
        trailingSlash = true,
        cloudflareFronted = true,
        catalogKey = "missav",
        downloadFolder = "MissAV",
        checkInKey = "missav",
        downloadGroupName = "MissAV",
        supportsSubscriptions = true,
        usesPagesTab = false,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = false,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        playlistLongPress = true,
    )

    fun create(): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = MissAvHomeRoute,
            videoRoute = { videoCode, _ -> MissAvVideoRoute(videoCode, "/en/$videoCode") },
            videoRouteFull = { videoCode, path, _, _ -> MissAvVideoRoute(videoCode, path ?: "/en/$videoCode") },
            searchRoute = { query -> MissAvSearchRoute(query) },
            navHost = { p ->
                MissAvNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                val history = d.historyIcon
                listOf(
                    SiteDrawerSection(d.browseTitle, listOf(d.home, d.checkIn)),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), history, MissAvHistoryRoute),
                            d.gatedEntry(d.str(R.string.missav_acc_saved), R.drawable.ic_drawer_bookmark, MissAvSavedRoute(0), d.loggedIn, MissAvLoginRoute),
                            d.gatedEntry(d.str(R.string.missav_acc_saved_actresses), R.drawable.ic_baseline_favorite_24, MissAvSavedRoute(1), d.loggedIn, MissAvLoginRoute),
                            d.gatedEntry(d.str(R.string.missav_acc_playlists), R.drawable.baseline_format_list_bulleted_24, MissAvPlaylistsRoute, d.loggedIn, MissAvLoginRoute),
                            d.gatedEntry(d.str(R.string.missav_acc_site_history), history, MissAvSiteHistoryRoute, d.loggedIn, MissAvLoginRoute),
                        ),
                    ),
                )
            },
            rebuildNetwork = { MissAvNetwork.get().rebuildNetwork() },
        ),
    )
}
