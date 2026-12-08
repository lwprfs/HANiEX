package com.yenaly.han1meviewer.SitesHub.XHamster.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterNetwork
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterAccountRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterChannelsRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterCreatorsRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterHomeRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterLibraryRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterNavHost
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterPhotosRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterSearchRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterStarsRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection
import com.yenaly.han1meviewer.util.applicationContext

/** Site data and behaviour of XHamster, contributed to the registry by `XHamsterModule`. */
object XHamsterDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.XHAMSTER,
        catalogKey = "xhamster",
        displayName = applicationContext.getString(R.string.site_xhamster_name),
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_xhamster,
        descriptionRes = R.string.site_xhamster_description,
        accentColor = Color(0xFFEF6C00),
        defaultUrls = listOf("https://xhamster.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "xHamster",
        checkInKey = "xhamster",
        downloadGroupName = "xHamster",
        playlistLongPress = false,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = true,
        imageSetting = true,
        imageCardSetting = true,
        shortsCardSetting = true,
        supportsSubscriptions = true,
        usesPagesTab = false,
    )

    fun create(
        imageLoader: dagger.Lazy<XHamsterImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = XHamsterHomeRoute,
            videoRoute = { videoCode, resumePosition -> XHamsterVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> XHamsterSearchRoute(query = query) },
            navHost = { p ->
                XHamsterNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, XHamsterSearchRoute()),
                    entry(str(R.string.xhamster_categories), R.drawable.ic_drawer_category, XHamsterCategoriesRoute),
                    entry(str(R.string.xhamster_channels), R.drawable.ic_drawer_channel, XHamsterChannelsRoute),
                    entry(str(R.string.xhamster_creators), R.drawable.ic_drawer_creator, XHamsterCreatorsRoute),
                    entry(str(R.string.xhamster_photos), R.drawable.ic_drawer_photos, XHamsterPhotosRoute),
                    entry(str(R.string.xhamster_stars), R.drawable.ic_drawer_creator, XHamsterStarsRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, XHamsterHistoryRoute),
                    gatedEntry(str(R.string.xhamster_watch_history), history, XHamsterLibraryRoute("HISTORY"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_my_favorites), R.drawable.ic_baseline_favorite_24, XHamsterLibraryRoute("FAVORITES"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.watch_later), R.drawable.ic_baseline_watch_later_24, XHamsterLibraryRoute("WATCH_LATER"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_liked_videos), R.drawable.ic_baseline_thumb_up_alt_24, XHamsterLibraryRoute("LIKED"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_playlists), R.drawable.ic_drawer_category, XHamsterLibraryRoute("PLAYLISTS"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_my_subscriptions), R.drawable.ic_subscribtion, XHamsterLibraryRoute("SUBSCRIPTIONS"), loggedIn, XHamsterAccountRoute),
                ),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.size == 2 && segs[0] == "videos" ->
                    XHamsterConstants.codeFromUrl("/videos/${segs[1]}")?.let { SiteDeepLinkTarget.Video(it) }

                segs.size == 2 && segs[0] == "search" -> SiteDeepLinkTarget.Search(segs[1].trim())
                else -> null
            }
            },
            rebuildNetwork = { XHamsterNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            history = history,
            downloads = SiteDownloadBehavior(
client = { XHamsterNetwork.get().sharedOkHttpClient },
headers = { code ->
mapOf(
                "Referer" to com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants.REFERER,
                "Origin" to com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants.ORIGIN,
            )
},
resolveStream = resolve@{ code ->
                val repo = com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterRepo.instance()
                val detail = repo.detail(code).getOrThrow()
                val streams = repo.resolveStreams(detail)
                val target = com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterSettings
                    .preferredQuality.removeSuffix("p").toIntOrNull()
                val chosen = (if (target == null) null else
                    streams.filter { it.height in 1..target }.maxByOrNull { it.height })
                    ?: streams.firstOrNull { it.height == 0 }
                    ?: streams.maxByOrNull { it.height }
                    ?: return@resolve null
                SiteStream(chosen.url, chosen.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
