package com.yenaly.han1meviewer.SitesHub.Strawberry.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetwork
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryAccountSettingsRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryAnnouncementsRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryChatRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryCookieRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryHomeRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryNavHost
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberrySearchRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryVideoRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Strawberry, contributed to the registry by `StrawberryModule`. */
object StrawberryDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.STRAWBERRY,
        displayName = "Strawberry",
        category = SiteCategory.ONION,
        logoRes = R.drawable.s_switch_strawberry,
        descriptionRes = R.string.site_strawberry_description,
        accentColor = Color(0xFFE91E63),
        defaultUrls = StrawberryConstants.STRAWBERRY_URL.toList(),
        trailingSlash = true,
        cloudflareFronted = false,
        catalogKey = null,
        downloadFolder = "Strawberry",
        checkInKey = "strawberry",
        downloadGroupName = "Strawberry",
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
            homeRoute = StrawberryHomeRoute,
            videoRoute = { videoCode, _ -> StrawberryVideoRoute(videoId = videoCode) },
            searchRoute = { query -> StrawberrySearchRoute(query = query) },
            navHost = { p ->
                StrawberryNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, StrawberrySearchRoute()),
                            d.entry(d.str(R.string.drawer_chat), R.drawable.baseline_forum_24, StrawberryChatRoute),
                            d.entry(d.str(R.string.announcement), R.drawable.ic_baseline_newspaper_24, StrawberryAnnouncementsRoute),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, StrawberryHistoryRoute)),
                    ),
                    SiteDrawerSection(
                        d.accountTitle,
                        listOf(
                            d.entry(d.str(R.string.drawer_cookies_sign_in), R.drawable.ic_baseline_cookie_24, StrawberryCookieRoute),
                            d.gatedEntry(d.str(R.string.drawer_account_session), R.drawable.ic_baseline_person_24, StrawberryAccountSettingsRoute, d.loggedIn, StrawberryCookieRoute),
                        ),
                    ),
                )
            },
            rebuildNetwork = { StrawberryNetwork.get().rebuildNetwork() },
        ),
    )
}
