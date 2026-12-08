package com.yenaly.han1meviewer.SitesHub.Cosplaytele.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleNetwork
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleHomeRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleListRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleNavHost
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplaytelePostRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleSearchRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleSettingsRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Cosplaytele, contributed to the registry by `CosplayteleModule`. */
object CosplayteleDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.COSPLAYTELE,
        displayName = "Cosplaytele",
        category = SiteCategory.GALLERY_COSPLAY,
        logoRes = R.drawable.s_switch_cosplaytele,
        descriptionRes = R.string.site_cosplaytele_description,
        accentColor = Color(0xFFE91E63),
        defaultUrls = listOf("https://cosplaytele.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Cosplaytele",
        checkInKey = "cosplaytele",
        downloadGroupName = "Cosplaytele",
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
        imageLoader: dagger.Lazy<CosplayteleImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = CosplayteleHomeRoute,
            videoRoute = { videoCode, resumePosition -> CosplaytelePostRoute(slug = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> CosplayteleSearchRoute(query = query) },
            navHost = { p ->
                CosplayteleNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CosplayteleSearchRoute()),
                    entry(
                        str(R.string.cosplaytele_drawer_24h), history,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_24H.path, CosplayteleConstants.SECTION_24H.title),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_videos), R.drawable.ic_drawer_photos,
                        CosplayteleListRoute(CosplayteleConstants.HOME_SECTIONS[2].path, CosplayteleConstants.HOME_SECTIONS[2].title),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_top_search), R.drawable.ic_drawer_label,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_TOP_SEARCH.path, CosplayteleConstants.SECTION_TOP_SEARCH.title, true),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_best), R.drawable.ic_drawer_creator,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_BEST.path, CosplayteleConstants.SECTION_BEST.title, true),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_explore), R.drawable.ic_drawer_category,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_EXPLORE.path, CosplayteleConstants.SECTION_EXPLORE.title, true),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CosplayteleHistoryRoute),
                ),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.isEmpty() -> r.keyword("s")?.let { SiteDeepLinkTarget.Search(it) }
                else -> CosplayteleConstants.slugFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { CosplayteleNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.cosplaytele_settings_title,
                summaryRes = R.string.cosplaytele_settings_summary,
                route = CosplayteleSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.cosplaytele_pref_quality, R.string.cosplaytele_photo_columns,
        R.string.cosplaytele_viewer_tap, R.string.cosplaytele_troubleshooting,
        R.string.cosplaytele_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { CosplayteleNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleNetwork.get()
                    .streamRefererFor(code)
                mapOf(
                    "Referer" to referer,
                    "Origin" to com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants.STREAM_ORIGIN,
                )
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleRepo.instance()
                    .detail(code).getOrThrow()
                val ref = detail.videos.firstOrNull() ?: return@resolve null
                val resolver = com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleStreamResolver.instance()
                val stream = resolver.choose(
                    resolver.resolve(ref, detail.pageUrl),
                    com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleSettings.preferredQuality,
                ) ?: return@resolve null
                com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
