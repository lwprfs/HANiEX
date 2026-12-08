package com.yenaly.han1meviewer.SitesHub.FapFolder.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetwork
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderAccountRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderCookiesRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderFollowedCommunitiesRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderHomeRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderImageFolderRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderLoginRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderNavHost
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderPostRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSavedRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of FapFolder, contributed to the registry by `FapFolderModule`. */
object FapFolderDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.FAPFOLDER,
        displayName = "FapFolder",
        category = SiteCategory.CREATOR,
        logoRes = R.drawable.s_switch_fapfolder,
        descriptionRes = R.string.site_community_feed_albums_and_videos,
        accentColor = Color(0xFFD81B60),
        defaultUrls = listOf("https://fapfolder.club/"),
        trailingSlash = true,
        cloudflareFronted = true,
        catalogKey = null,
        downloadFolder = "FapFolder",
        checkInKey = "fapfolder",
        downloadGroupName = "FapFolder",
        supportsSubscriptions = true,
        usesPagesTab = false,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = false,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        playlistLongPress = false,
    )

    fun create(): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = FapFolderHomeRoute,
            videoRoute = { videoCode, _ -> FapFolderPostRoute(slugOrId = videoCode, autoPlay = false) },
            videoRouteFull = { videoCode, path, _, autoPlay ->
                FapFolderPostRoute(slugOrId = path ?: videoCode, autoPlay = autoPlay)
            },
            searchRoute = { query -> FapFolderSearchRoute(query = query) },
            navHost = { p ->
                FapFolderNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                listOf(
                    SiteDrawerSection(
                        d.browseTitle,
                        listOf(
                            d.home,
                            d.checkIn,
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, FapFolderSearchRoute()),
                            d.entry(d.str(R.string.drawer_search_history), R.drawable.ic_drawer_search_history, FapFolderSearchHistoryRoute),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), d.historyIcon, FapFolderHistoryRoute),
                            d.gatedEntry(d.str(R.string.saved), R.drawable.ic_drawer_bookmark, FapFolderSavedRoute, d.loggedIn, FapFolderLoginRoute),
                            d.entry(d.str(R.string.drawer_downloaded_photos), R.drawable.ic_baseline_image_24, FapFolderImageFolderRoute),
                            d.gatedEntry(d.str(R.string.drawer_followed_communities), R.drawable.ic_drawer_groups, FapFolderFollowedCommunitiesRoute, d.loggedIn, FapFolderLoginRoute),
                        ),
                    ),
                    SiteDrawerSection(
                        d.accountTitle,
                        buildList {
                            if (!d.loggedIn) add(d.entry(d.str(R.string.login), R.drawable.ic_baseline_unlock_24, FapFolderLoginRoute))
                            add(d.gatedEntry(d.str(R.string.site_my_account), R.drawable.ic_baseline_person_24, FapFolderAccountRoute, d.loggedIn, FapFolderLoginRoute))
                            add(d.entry(d.str(R.string.cookies_label), R.drawable.ic_baseline_cookie_24, FapFolderCookiesRoute))
                        },
                    ),
                )
            },
            rebuildNetwork = {
                FapFolderNetwork.get().initialize()
                FapFolderNetwork.get().rebuildNetwork()
            },
        ),
    )
}
