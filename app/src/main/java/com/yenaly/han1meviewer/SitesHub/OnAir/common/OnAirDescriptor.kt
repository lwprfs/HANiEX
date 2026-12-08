package com.yenaly.han1meviewer.SitesHub.OnAir.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirNetwork
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirAccountSettingsRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirAnnouncementsRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirChatRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirCookieRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirHistoryRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirHomeRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirNavHost
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirPicturesRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirSearchRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirTagsIndexRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirVideoRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirConstants
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of OnAir, contributed to the registry by `OnAirModule`. */
object OnAirDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.ONAIR,
        displayName = "OnAir",
        category = SiteCategory.ONION,
        logoRes = R.drawable.s_switch_onair,
        descriptionRes = R.string.site_self_hosted_onion_video_site,
        accentColor = Color(0xFF00897B),
        defaultUrls = OnAirConstants.ONAIR_URL.toList(),
        trailingSlash = true,
        cloudflareFronted = false,
        catalogKey = null,
        downloadFolder = "OnAir",
        checkInKey = "onair",
        downloadGroupName = "OnAir",
        supportsSubscriptions = false,
        usesPagesTab = false,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = true,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        playlistLongPress = false,
    )

    fun create(): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = OnAirHomeRoute,
            videoRoute = { videoCode, _ -> OnAirVideoRoute(videoId = videoCode) },
            searchRoute = { query -> OnAirSearchRoute(query = query) },
            navHost = { p ->
                OnAirNavHost(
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
                            d.entry(d.str(R.string.drawer_tags), R.drawable.ic_drawer_label, OnAirTagsIndexRoute),
                            d.entry(d.str(R.string.drawer_pictures), R.drawable.ic_baseline_image_24, OnAirPicturesRoute),
                            d.entry(d.str(R.string.drawer_chat), R.drawable.baseline_forum_24, OnAirChatRoute),
                            d.entry(d.str(R.string.announcement), R.drawable.ic_baseline_newspaper_24, OnAirAnnouncementsRoute),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, OnAirHistoryRoute)),
                    ),
                    SiteDrawerSection(
                        d.accountTitle,
                        listOf(
                            d.entry(d.str(R.string.drawer_cookies_sign_in), R.drawable.ic_baseline_cookie_24, OnAirCookieRoute),
                            d.gatedEntry(d.str(R.string.drawer_account_session), R.drawable.ic_baseline_person_24, OnAirAccountSettingsRoute, d.loggedIn, OnAirCookieRoute),
                        ),
                    ),
                )
            },
            rebuildNetwork = { OnAirNetwork.get().rebuildNetwork() },
        ),
    )
}
