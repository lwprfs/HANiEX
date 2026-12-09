package com.yenaly.han1meviewer.SitesHub.XFetish.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishNetwork
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishEntityRoute
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishHomeRoute
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishListRoute
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishNavHost
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishSearchRoute
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishSettingsRoute
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object XFetishDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.XFETISH,
        displayName = "X-Fetish",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_xfetish,
        descriptionRes = R.string.site_xfetish_description,
        accentColor = Color(0xFFDC0000),
        defaultUrls = listOf("https://x-fetish.tube"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "XFetish",
        checkInKey = "xfetish",
        downloadGroupName = "XFetish",
        playlistLongPress = true,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = true,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        imageLoader: dagger.Lazy<XFetishImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = XFetishHomeRoute,
            videoRoute = { videoCode, resumePosition -> XFetishVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> XFetishSearchRoute(query = query) },
            navHost = { p ->
                XFetishNavHost(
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
        listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, XFetishSearchRoute()),
                    entry(str(R.string.xfetish_models), R.drawable.baseline_grid_24, XFetishEntityRoute("models")),
                    entry(str(R.string.xfetish_albums), R.drawable.baseline_grid_24, XFetishEntityRoute("albums")),
                    entry("Latest", R.drawable.baseline_grid_24, XFetishListRoute("Latest", "/video/")),
                    entry("Longest", R.drawable.baseline_grid_24, XFetishListRoute("Longest", "/free/?by=duration")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, XFetishHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.isEmpty() -> null
                segs.first() == "search" -> r.keyword("q")?.let { SiteDeepLinkTarget.Search(it) }
                else -> XFetishConstants.videoCodeFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { XFetishNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.xfetish_settings_playback_title,
                summaryRes = R.string.xfetish_settings_playback_summary,
                route = XFetishSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.xfetish_home_sections, R.string.xfetish_troubleshooting,
        R.string.xfetish_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { XFetishNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer)

},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)

},
            ),
        ),
    )
}
