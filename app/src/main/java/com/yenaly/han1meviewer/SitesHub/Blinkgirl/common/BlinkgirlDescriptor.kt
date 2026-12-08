package com.yenaly.han1meviewer.SitesHub.Blinkgirl.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote.BlinkgirlNetwork
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlBrowseRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlHomeRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlNavHost
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlAlbumRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlSearchRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Blinkgirl, contributed to the registry by `BlinkgirlModule`. */
object BlinkgirlDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.BLINKGIRL,
        displayName = "Blinkgirl",
        category = SiteCategory.GALLERY_COSPLAY,
        logoRes = R.drawable.s_switch_blinkgirl,
        descriptionRes = R.string.site_blinkgirl_description,
        accentColor = Color(0xFFEC407A),
        defaultUrls = listOf("https://blinkgirl.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Blinkgirl",
        checkInKey = "blinkgirl",
        downloadGroupName = "Blinkgirl",
        playlistLongPress = true,
        playerSettings = false,
        gridColumnsSetting = true,
        cardDetailSetting = false,
        imageSetting = true,
        imageCardSetting = true,
        shortsCardSetting = false,
        supportsSubscriptions = false,
        usesPagesTab = false,
    )

    fun create(
        imageLoader: dagger.Lazy<BlinkgirlImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = BlinkgirlHomeRoute,
            videoRoute = { videoCode, _ -> BlinkgirlAlbumRoute(videoCode = videoCode) },
            searchRoute = { query -> BlinkgirlSearchRoute(query = query) },
            navHost = { p ->
                BlinkgirlNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, BlinkgirlSearchRoute()),
                            d.entry(d.str(R.string.blinkgirl_drawer_categories), R.drawable.ic_drawer_category, BlinkgirlBrowseRoute),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), d.historyIcon, BlinkgirlHistoryRoute),
                        ),
                    ),
                )
            },
            deepLink = { r ->
                when {
                    r.segments.isEmpty() -> r.keyword("s")?.let { SiteDeepLinkTarget.Search(it) }
                    r.segments.size == 1 ->
                        BlinkgirlConstants.albumCodeFromUrl(r.url.toString())?.let { SiteDeepLinkTarget.Video(it) }
                    else -> null
                }
            },
            rebuildNetwork = { BlinkgirlNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            history = history,
            downloads = SiteDownloadBehavior(
                client = { BlinkgirlNetwork.get().streamClient },
                headers = { _ -> BlinkgirlNetwork.get().mediaHeaders() },
            ),
        ),
    )
}
