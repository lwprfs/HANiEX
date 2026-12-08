package com.yenaly.han1meviewer.SitesHub.RedGifs.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsNetwork
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.browse.RedGifsUsersMode
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsFeedRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsGifRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsHomeRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsImagesRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsLoginRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsNavHost
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsNichesRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsSearchRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsSettingsRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsUsersRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerEntry
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/**
 * Site data and behaviour of RedGifs, contributed to the registry by `RedGifsModule`.
 *
 * RedGifs has no watch history and no download behaviour. Its login branch (`SiteLoginStatus`),
 * account row (`SiteSettingsProvider`) and social style (`SocialStyles`) stay in the shared files.
 */
object RedGifsDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.REDGIFS,
        displayName = "RedGifs",
        category = SiteCategory.GIF_SHORTS,
        logoRes = R.drawable.s_switch_redgifs,
        descriptionRes = R.string.site_redgifs_description,
        accentColor = Color(0xFFE5334B),
        defaultUrls = listOf("https://www.redgifs.com"),
        trailingSlash = false,
        cloudflareFronted = false,
        downloadFolder = "RedGifs",
        checkInKey = "redgifs",
        downloadGroupName = "RedGifs",
        playlistLongPress = false,
        playerSettings = true,
        gridColumnsSetting = false,
        cardDetailSetting = false,
        imageSetting = false,
        imageCardSetting = false,
        shortsCardSetting = true,
        supportsSubscriptions = true,
        usesPagesTab = false,
    )

    fun create(
        imageLoader: dagger.Lazy<RedGifsImageLoader>,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = RedGifsHomeRoute,
            videoRoute = { videoCode, _ -> RedGifsGifRoute(id = videoCode) },
            searchRoute = { query -> RedGifsSearchRoute(query = query) },
            navHost = { p ->
                RedGifsNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                val signedIn = RedGifsAuth.instance().isLoggedIn
                fun gated(
                    title: String,
                    icon: Int,
                    route: androidx.navigation3.runtime.NavKey,
                ) = SiteDrawerEntry(title, icon, locked = !signedIn) { nav ->
                    nav.navigateSafely(if (signedIn) route else RedGifsLoginRoute)
                }
                listOf(
                    SiteDrawerSection(
                        d.browseTitle,
                        listOf(
                            d.home,
                            d.checkIn,
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, RedGifsSearchRoute()),
                            d.entry(d.str(R.string.redgifs_niches), R.drawable.baseline_grid_24, RedGifsNichesRoute()),
                            d.entry(d.str(R.string.redgifs_tab_images), R.drawable.baseline_grid_24, RedGifsImagesRoute),
                            d.entry(
                                d.str(R.string.redgifs_creators), R.drawable.ic_video_person_24,
                                RedGifsUsersRoute(RedGifsUsersMode.CREATORS.name),
                            ),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            gated(
                                d.str(R.string.redgifs_liked), R.drawable.ic_baseline_favorite_24,
                                RedGifsFeedRoute("liked", "", d.str(R.string.redgifs_liked)),
                            ),
                            gated(
                                d.str(R.string.redgifs_following), R.drawable.ic_video_person_24,
                                RedGifsUsersRoute(RedGifsUsersMode.FOLLOWING.name),
                            ),
                        ),
                    ),
                )
            },
            deepLink = { r ->
                if (r.segments.size == 2 && r.segments[0] == "watch" && r.segments[1].isNotBlank()) {
                    SiteDeepLinkTarget.Video(r.segments[1])
                } else null
            },
            rebuildNetwork = { RedGifsNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.redgifs_settings_title,
                summaryRes = R.string.redgifs_settings_summary,
                route = RedGifsSettingsRoute,
                resetDefaults = { RedGifsSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.redgifs_pref_blocked_tags, R.string.redgifs_pref_content,
                    R.string.redgifs_pref_quality, R.string.redgifs_pref_verified_only,
                ),
            ),
        ),
    )
}
