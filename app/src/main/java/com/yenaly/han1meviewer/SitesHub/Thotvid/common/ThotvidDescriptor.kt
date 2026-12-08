package com.yenaly.han1meviewer.SitesHub.Thotvid.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidNetwork
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidEntityRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidHomeRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidListRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidNavHost
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidSearchRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidSettingsRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Thotvid, contributed to the registry by `ThotvidModule`. */
object ThotvidDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.THOTVID,
        displayName = "Thotvid",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_thotvid,
        descriptionRes = R.string.site_thotvid_description,
        accentColor = Color(0xFFE54B92),
        defaultUrls = listOf("https://thotvid.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Thotvid",
        checkInKey = "thotvid",
        downloadGroupName = "Thotvid",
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
        imageLoader: dagger.Lazy<ThotvidImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = ThotvidHomeRoute,
            videoRoute = { videoCode, resumePosition -> ThotvidVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> ThotvidSearchRoute(query = query) },
            navHost = { p ->
                ThotvidNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, ThotvidSearchRoute()),
                    entry(str(R.string.thotvid_models), R.drawable.baseline_grid_24, ThotvidEntityRoute("actors")),
                    entry(str(R.string.thotvid_categories), R.drawable.baseline_grid_24, ThotvidEntityRoute("categories")),
                    entry("Most Viewed", R.drawable.baseline_grid_24, ThotvidListRoute("Most Viewed", "/?filter=most-viewed")),
                    entry("Longest", R.drawable.baseline_grid_24, ThotvidListRoute("Longest", "/?filter=longest")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, ThotvidHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.isEmpty() -> r.keyword("s")?.let { SiteDeepLinkTarget.Search(it) }
                else -> ThotvidConstants.codeFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { ThotvidNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.thotvid_settings_playback_title,
                summaryRes = R.string.thotvid_settings_playback_summary,
                route = ThotvidSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.thotvid_home_sections, R.string.thotvid_troubleshooting,
        R.string.thotvid_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { ThotvidNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer)
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
