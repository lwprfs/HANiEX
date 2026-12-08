package com.yenaly.han1meviewer.SitesHub.Coser.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserNetwork
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserHomeRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserListRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserNavHost
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserPostRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserSearchRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserSettingsRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Coser, contributed to the registry by `CoserModule`. */
object CoserDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.COSER,
        displayName = "Coser",
        category = SiteCategory.GALLERY_COSPLAY,
        logoRes = R.drawable.s_switch_coser,
        descriptionRes = R.string.site_coser_description,
        accentColor = Color(0xFF7C4DFF),
        defaultUrls = listOf("https://coser.tv"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Coser",
        checkInKey = "coser",
        downloadGroupName = "Coser",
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
        imageLoader: dagger.Lazy<CoserImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = CoserHomeRoute,
            videoRoute = { videoCode, resumePosition -> CoserPostRoute(slug = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> CoserSearchRoute(query = query) },
            navHost = { p ->
                CoserNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CoserSearchRoute()),
                    entry(
                        str(R.string.coser_drawer_trending), history,
                        CoserListRoute(CoserConstants.SECTION_TRENDING.path, CoserConstants.SECTION_TRENDING.title),
                    ),
                    entry(
                        str(R.string.coser_drawer_latest), R.drawable.ic_drawer_photos,
                        CoserListRoute(CoserConstants.SECTION_LATEST.path, CoserConstants.SECTION_LATEST.title),
                    ),
                    entry(
                        str(R.string.coser_drawer_most_viewed), R.drawable.ic_drawer_creator,
                        CoserListRoute(CoserConstants.SECTION_MOST_VIEWED.path, CoserConstants.SECTION_MOST_VIEWED.title),
                    ),
                    entry(
                        str(R.string.coser_drawer_series), R.drawable.ic_drawer_category,
                        CoserListRoute(CoserConstants.SECTION_SERIES.path, CoserConstants.SECTION_SERIES.title, true),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CoserHistoryRoute),
                ),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.size == 1 && segs[0] == "search" -> r.keyword("q")?.let { SiteDeepLinkTarget.Search(it) }
                else -> CoserConstants.slugFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { CoserNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.coser_settings_title,
                summaryRes = R.string.coser_settings_summary,
                route = CoserSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.Coser.common.CoserSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.coser_pref_quality, R.string.coser_photo_columns, R.string.coser_viewer_tap,
        R.string.coser_troubleshooting, R.string.coser_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { CoserNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserNetwork.get()
                    .streamRefererFor(code)
                mapOf(
                    "Referer" to referer,
                    "Origin" to com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants.STREAM_ORIGIN,
                )
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserRepo.instance()
                    .detail(code).getOrThrow()
                val ref = detail.videos.firstOrNull() ?: return@resolve null
                val resolver = com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserStreamResolver.instance()
                val stream = resolver.choose(
                    resolver.resolve(ref, detail.pageUrl, 0),
                    com.yenaly.han1meviewer.SitesHub.Coser.common.CoserSettings.preferredQuality,
                ) ?: return@resolve null
                com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
