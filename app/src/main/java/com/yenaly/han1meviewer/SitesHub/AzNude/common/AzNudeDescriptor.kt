package com.yenaly.han1meviewer.SitesHub.AzNude.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.AzNude.data.remote.AzNudeNetwork
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeHomeRoute
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeListRoute
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeNavHost
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeSearchRoute
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeSettingsRoute
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object AzNudeDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.AZNUDE,
        displayName = "AZNude",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_aznude,
        descriptionRes = R.string.site_aznude_description,
        accentColor = Color(0xFFF0A404),
        defaultUrls = listOf("https://www.aznude.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "AZNude",
        checkInKey = "aznude",
        downloadGroupName = "AZNude",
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
        imageLoader: dagger.Lazy<AzNudeImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = AzNudeHomeRoute,
            videoRoute = { videoCode, resumePosition -> AzNudeVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> AzNudeSearchRoute(query = query) },
            navHost = { p ->
                AzNudeNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, AzNudeSearchRoute()),
                    entry("Trending celebs", R.drawable.baseline_grid_24, AzNudeListRoute("Trending celebs", "/browse/celebs/trending")),
                    entry("Popular celebs", R.drawable.baseline_grid_24, AzNudeListRoute("Popular celebs", "/browse/celebs/popular/days")),
                    entry("Latest videos", R.drawable.baseline_grid_24, AzNudeListRoute("Latest videos", "/browse/videos/recent")),
                    entry("Movies", R.drawable.baseline_grid_24, AzNudeListRoute("Movies", "/browse/movies/updated")),
                    entry("Daily playlists", R.drawable.baseline_grid_24, AzNudeListRoute("Daily playlists", "/browse/playlists/recent")),
                    entry(str(R.string.aznude_categories), R.drawable.baseline_grid_24, AzNudeCategoriesRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, AzNudeHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                val segs = r.segments
                // Only video pages open in the app. Celeb / movie / list pages, the Google CSE
                // search page, static pages and the cdn*.aznude.com media hosts return null.
                when {
                    r.url.host.startsWith("cdn", ignoreCase = true) -> null
                    segs.size >= 3 && (segs[0] == "azncdn" || segs[0] == "mrskin") ->
                        AzNudeConstants.codeFromUrl(r.url.toString())?.let { SiteDeepLinkTarget.Video(it) }
                    else -> null
                }
            },
            rebuildNetwork = { AzNudeNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.aznude_settings_playback_title,
                summaryRes = R.string.aznude_settings_playback_summary,
                route = AzNudeSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.aznude_home_sections, R.string.aznude_troubleshooting,
        R.string.aznude_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { AzNudeNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.AzNude.data.remote.AzNudeNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))

},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.AzNude.data.remote.AzNudeRepo.instance()
                    .detail(code).getOrThrow()
                // downloads use the HD / HQ / LQ mp4; the HLS master is only for streaming
                val source = detail.sources.filter { !it.url.contains(".m3u8", ignoreCase = true) }
                    .maxByOrNull { it.height } ?: detail.sources.firstOrNull() ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)

},
            ),
        ),
    )
}
