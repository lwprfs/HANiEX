package com.yenaly.han1meviewer.SitesHub.HentaiMama.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLibraryTab
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaAccountRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaHomeRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaLibraryRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaNavHost
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaPlaylistsRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaRecentEpisodesRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaSearchRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaUpcomingRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaVideoRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of HentaiMama, contributed to the registry by `HentaiMamaModule`. */
object HentaiMamaDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.HENTAIMAMA,
        displayName = "HentaiMama",
        category = SiteCategory.ANIME_HENTAI,
        logoRes = R.drawable.s_switch_hentaimama,
        descriptionRes = R.string.site_hentai_streaming_site,
        accentColor = Color(0xFF8E24AA),
        defaultUrls = listOf(
            "https://hentaimama.io",
            "https://hentaimama.com",
            "https://hentaimama.net",
        ),
        trailingSlash = false,
        cloudflareFronted = true,
        catalogKey = null,
        downloadFolder = "HentaiMama",
        checkInKey = "hentaimama",
        downloadGroupName = "HentaiMama",
        supportsSubscriptions = true,
        usesPagesTab = true,
        playerSettings = true,
        gridColumnsSetting = false,
        cardDetailSetting = true,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        playlistLongPress = true,
    )

    fun create(
        imageLoader: dagger.Lazy<HentaiMamaImageLoader>,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = HentaiMamaHomeRoute,
            videoRoute = { videoCode, resumePosition ->
                HentaiMamaVideoRoute(
                    videoCode = videoCode,
                    path = "/episodes/$videoCode/",
                    resumePosition = resumePosition,
                )
            },
            videoRouteFull = { videoCode, path, resumePosition, _ ->
                HentaiMamaVideoRoute(
                    videoCode = videoCode,
                    path = path?.takeIf { it.isNotBlank() } ?: "/episodes/$videoCode/",
                    resumePosition = resumePosition,
                )
            },
            searchRoute = { query -> HentaiMamaSearchRoute(query) },
            navHost = { p ->
                HentaiMamaNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                val history = d.historyIcon
                listOf(
                    SiteDrawerSection(
                        d.browseTitle,
                        listOf(
                            d.home,
                            d.checkIn,
                            d.entry(d.str(R.string.drawer_recent_episodes), R.drawable.ic_baseline_update_24, HentaiMamaRecentEpisodesRoute),
                            d.entry(d.str(R.string.drawer_upcoming), R.drawable.ic_baseline_access_time_24, HentaiMamaUpcomingRoute),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), history, HentaiMamaHistoryRoute),
                            d.entry(d.str(R.string.play_list), R.drawable.baseline_format_list_bulleted_24, HentaiMamaPlaylistsRoute),
                            d.gatedEntry(d.str(R.string.hm_acc_fav_series), R.drawable.ic_baseline_favorite_24, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.SERIES.name), d.loggedIn, HentaiMamaAccountRoute),
                            d.gatedEntry(d.str(R.string.hm_acc_fav_episodes), R.drawable.ic_baseline_favorite_24, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.EPISODES.name), d.loggedIn, HentaiMamaAccountRoute),
                            d.gatedEntry(d.str(R.string.hm_acc_my_playlists), R.drawable.baseline_format_list_bulleted_24, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.PLAYLISTS.name), d.loggedIn, HentaiMamaAccountRoute),
                            d.gatedEntry(d.str(R.string.hm_acc_cloud_history), history, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.HISTORY.name), d.loggedIn, HentaiMamaAccountRoute),
                            d.entry(d.str(R.string.hm_acc_title), R.drawable.ic_baseline_person_24, HentaiMamaAccountRoute),
                        ),
                    ),
                )
            },
            rebuildNetwork = { HentaiMamaNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
        ),
    )
}
