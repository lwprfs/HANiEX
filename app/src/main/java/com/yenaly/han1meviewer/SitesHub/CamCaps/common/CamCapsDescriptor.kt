package com.yenaly.han1meviewer.SitesHub.CamCaps.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsNetwork
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsHomeRoute
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsListRoute
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsNavHost
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsSearchRoute
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsSettingsRoute
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object CamCapsDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.CAMCAPS,
        displayName = "CamCaps",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_camcaps,
        descriptionRes = R.string.site_camcaps_description,
        accentColor = Color(0xFF8D61D7),
        defaultUrls = listOf("https://camcaps.tv"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "CamCaps",
        checkInKey = "camcaps",
        downloadGroupName = "CamCaps",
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
        imageLoader: dagger.Lazy<CamCapsImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = CamCapsHomeRoute,
            videoRoute = { videoCode, resumePosition -> CamCapsVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> CamCapsSearchRoute(query = query) },
            navHost = { p ->
                CamCapsNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CamCapsSearchRoute()),
                    entry("HD Videos", R.drawable.baseline_grid_24, CamCapsListRoute("HD Videos", "/videos/0dayporn")),
                    entry("Fans", R.drawable.baseline_grid_24, CamCapsListRoute("Fans", "/search/videos/onlyfans")),
                    entry(str(R.string.camcaps_categories), R.drawable.baseline_grid_24, CamCapsCategoriesRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, CamCapsHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                // `/video/{id}/{slug}` and `/search/videos/{query}` only; categories, tags, users,
                // login and everything else give null.
                val segs = r.segments
                when {
                    segs.size in 2..3 && segs[0] == "video" ->
                        CamCapsConstants.codeFromUrl(r.url.toString())?.let { SiteDeepLinkTarget.Video(it) }
                    segs.size == 3 && segs[0] == "search" && segs[1] == "videos" && segs[2].isNotBlank() ->
                        SiteDeepLinkTarget.Search(segs[2].trim())
                    else -> null
                }
            },
            rebuildNetwork = { CamCapsNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.camcaps_settings_playback_title,
                summaryRes = R.string.camcaps_settings_playback_summary,
                route = CamCapsSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.camcaps_home_sections, R.string.camcaps_troubleshooting,
        R.string.camcaps_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { CamCapsNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))

},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)

},
            ),
        ),
    )
}
