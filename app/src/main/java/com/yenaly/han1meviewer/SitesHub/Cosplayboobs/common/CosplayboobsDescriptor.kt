package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsHomeRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsListRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsNavHost
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsPostRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsSearchRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsSettingsRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Cosplayboobs, contributed to the registry by `CosplayboobsModule`. */
object CosplayboobsDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.COSPLAYBOOBS,
        displayName = "Cosplayboobs",
        category = SiteCategory.GALLERY_COSPLAY,
        logoRes = R.drawable.s_switch_cosplayboobs,
        descriptionRes = R.string.site_cosplayboobs_description,
        accentColor = Color(0xFFFF5722),
        defaultUrls = listOf("https://cosplayboobs.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Cosplayboobs",
        checkInKey = "cosplayboobs",
        downloadGroupName = "Cosplayboobs",
        playlistLongPress = true,
        playerSettings = true,
        gridColumnsSetting = false,
        cardDetailSetting = false,
        imageSetting = true,
        imageCardSetting = true,
        shortsCardSetting = false,
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        imageLoader: dagger.Lazy<CosplayboobsImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = CosplayboobsHomeRoute,
            videoRoute = { videoCode, resumePosition -> CosplayboobsPostRoute(slug = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> CosplayboobsSearchRoute(query = query) },
            navHost = { p ->
                CosplayboobsNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CosplayboobsSearchRoute()),
                    entry(
                        str(R.string.cosplayboobs_drawer_top), history,
                        CosplayboobsListRoute(CosplayboobsConstants.SECTION_TOP.path, CosplayboobsConstants.SECTION_TOP.title),
                    ),
                    entry(
                        str(R.string.cosplayboobs_drawer_videos), R.drawable.ic_drawer_photos,
                        CosplayboobsListRoute(CosplayboobsConstants.SECTION_VIDEOS.path, CosplayboobsConstants.SECTION_VIDEOS.title),
                    ),
                    entry(
                        str(R.string.cosplayboobs_drawer_explore), R.drawable.ic_drawer_category,
                        CosplayboobsListRoute(CosplayboobsConstants.SECTION_EXPLORE.path, CosplayboobsConstants.SECTION_EXPLORE.title, true),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CosplayboobsHistoryRoute),
                ),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.size == 1 && segs[0] == "search" ->
                    r.keyword("search")?.let { SiteDeepLinkTarget.Search(it) }

                else -> CosplayboobsConstants.slugFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { CosplayboobsNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.cosplayboobs_settings_title,
                summaryRes = R.string.cosplayboobs_settings_summary,
                route = CosplayboobsSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.cosplayboobs_pref_quality, R.string.cosplayboobs_photo_columns,
        R.string.cosplayboobs_viewer_tap, R.string.cosplayboobs_troubleshooting,
        R.string.cosplayboobs_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { CosplayboobsNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork.get()
                    .streamRefererFor(code)
                mapOf(
                    "Referer" to referer,
                    "Origin" to com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants.STREAM_ORIGIN,
                )
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsRepo.instance()
                    .detail(code).getOrThrow()
                val ref = detail.videos.firstOrNull() ?: return@resolve null
                val resolver = com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsStreamResolver.instance()
                val stream = resolver.choose(
                    resolver.resolve(ref, detail.pageUrl),
                    com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsSettings.preferredQuality,
                ) ?: return@resolve null
                com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
