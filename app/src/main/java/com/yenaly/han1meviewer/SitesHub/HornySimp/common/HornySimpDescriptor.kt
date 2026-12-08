package com.yenaly.han1meviewer.SitesHub.HornySimp.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpHistoryRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpHomeRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpListRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpModelsRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpNavHost
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpSearchRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpSettingsRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of HornySimp, contributed to the registry by `HornySimpModule`. */
object HornySimpDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.HORNYSIMP,
        displayName = "HornySimp",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_hornysimp,
        descriptionRes = R.string.site_hornysimp_description,
        accentColor = Color(0xFFD81B60),
        defaultUrls = listOf("https://hornysimp.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "HornySimp",
        checkInKey = "hornysimp",
        downloadGroupName = "HornySimp",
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
        imageLoader: dagger.Lazy<HornySimpImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = HornySimpHomeRoute,
            videoRoute = { videoCode, resumePosition -> HornySimpVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> HornySimpSearchRoute(query = query) },
            navHost = { p ->
                HornySimpNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, HornySimpSearchRoute()),
                    entry("Latest Leaks", R.drawable.baseline_grid_24, HornySimpListRoute("Latest Leaks", "/leaked-clips")),
                    entry("HD Porn", R.drawable.baseline_grid_24, HornySimpListRoute("HD Porn", "/hd-porns")),
                    entry("JAV", R.drawable.baseline_grid_24, HornySimpListRoute("JAV", "/jav")),
                    entry("Trending", R.drawable.baseline_grid_24, HornySimpListRoute("Trending", "/trending")),
                    entry(str(R.string.hornysimp_models_title), R.drawable.baseline_grid_24, HornySimpModelsRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, HornySimpHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.isEmpty() -> r.keyword("s")?.let { SiteDeepLinkTarget.Search(it) }
                else -> HornySimpConstants.codeFromUrl(url.toString())?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { HornySimpNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.hornysimp_settings_playback_title,
                summaryRes = R.string.hornysimp_settings_playback_summary,
                route = HornySimpSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.hornysimp_home_sections, R.string.hornysimp_troubleshooting,
        R.string.hornysimp_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { HornySimpNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer)
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.firstOrNull() ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
