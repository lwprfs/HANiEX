package com.yenaly.han1meviewer.SitesHub.FullVideos.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosNetwork
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosBrowseRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosHomeRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosNavHost
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosSearchRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosSettingsRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of FullVideos, contributed to the registry by `FullVideosModule`. */
object FullVideosDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.FULLVIDEOS,
        displayName = "FullVideos",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_fullvideos,
        descriptionRes = R.string.site_fullvideos_description,
        accentColor = Color(0xFF8AB4F8),
        defaultUrls = listOf("https://www.fullvideos.to"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "FullVideos",
        checkInKey = "fullvideos",
        downloadGroupName = "FullVideos",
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
        imageLoader: dagger.Lazy<FullVideosImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = FullVideosHomeRoute,
            videoRoute = { videoCode, resumePosition -> FullVideosVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> FullVideosSearchRoute(query = query) },
            navHost = { p ->
                FullVideosNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, FullVideosSearchRoute()),
                    entry(str(R.string.fullvideos_categories), R.drawable.baseline_grid_24, FullVideosBrowseRoute("categories")),
                    entry(str(R.string.fullvideos_models), R.drawable.baseline_grid_24, FullVideosBrowseRoute("models")),
                    entry(str(R.string.fullvideos_sites), R.drawable.baseline_grid_24, FullVideosBrowseRoute("sites")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, FullVideosHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.size >= 2 && segs[0] == "videos" ->
                    FullVideosConstants.codeFromUrl(path)?.let { SiteDeepLinkTarget.Video(it) }

                segs.size == 2 && segs[0] == "search" -> SiteDeepLinkTarget.Search(segs[1].trim())
                else -> null
            }
            },
            rebuildNetwork = { FullVideosNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.fullvideos_settings_playback_title,
                summaryRes = R.string.fullvideos_settings_playback_summary,
                route = FullVideosSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.fullvideos_home_sections, R.string.fullvideos_pref_quality,
        R.string.fullvideos_troubleshooting, R.string.fullvideos_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { FullVideosNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosRepo.instance()
                    .detail(code).getOrThrow()
                val target = com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosSettings
                    .preferredQuality.removeSuffix("p").toIntOrNull() ?: 1080
                val sorted = detail.sources.sortedByDescending { it.height }
                val source = sorted.firstOrNull { it.height in 1..target }
                    ?: sorted.lastOrNull() ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
