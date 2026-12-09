package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote.BestBondageVideosNetwork
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosHistoryRoute
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosHomeRoute
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosListRoute
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosNavHost
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosSearchRoute
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosSettingsRoute
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosTagsRoute
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object BestBondageVideosDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.BESTBONDAGEVIDEOS,
        displayName = "BestBondageVideos",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_bestbondagevideos,
        descriptionRes = R.string.site_bestbondagevideos_description,
        accentColor = Color(0xFFB71C1C),
        defaultUrls = listOf("https://bestbondagevideos.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "BestBondageVideos",
        checkInKey = "bestbondagevideos",
        downloadGroupName = "BestBondageVideos",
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
        imageLoader: dagger.Lazy<BestBondageVideosImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = BestBondageVideosHomeRoute,
            videoRoute = { videoCode, resumePosition -> BestBondageVideosVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> BestBondageVideosSearchRoute(query = query) },
            navHost = { p ->
                BestBondageVideosNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, BestBondageVideosSearchRoute()),
                    entry("Bondage", R.drawable.baseline_grid_24, BestBondageVideosListRoute("Bondage", "/category/bondage")),
                    entry("Bondage Sex", R.drawable.baseline_grid_24, BestBondageVideosListRoute("Bondage Sex", "/category/bondage-sex-2")),
                    entry(str(R.string.bestbondagevideos_tags_title), R.drawable.baseline_grid_24, BestBondageVideosTagsRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, BestBondageVideosHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.isEmpty() -> r.keyword("s")?.let { SiteDeepLinkTarget.Search(it) }
                else -> BestBondageVideosConstants.codeFromUrl(url.toString())?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { BestBondageVideosNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.bestbondagevideos_settings_playback_title,
                summaryRes = R.string.bestbondagevideos_settings_playback_summary,
                route = BestBondageVideosSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.bestbondagevideos_home_sections, R.string.bestbondagevideos_troubleshooting,
        R.string.bestbondagevideos_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { BestBondageVideosNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote.BestBondageVideosNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))

},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote.BestBondageVideosRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)

},
            ),
        ),
    )
}
