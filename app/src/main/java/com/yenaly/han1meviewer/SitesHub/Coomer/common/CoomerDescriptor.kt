package com.yenaly.han1meviewer.SitesHub.Coomer.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerNetwork
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerHomeRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerListRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerNavHost
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerPostRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerSearchRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerSettingsRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Coomer, contributed to the registry by `CoomerModule`. */
object CoomerDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.COOMER,
        displayName = "Coomer",
        category = SiteCategory.CREATOR,
        logoRes = R.drawable.s_switch_coomer,
        descriptionRes = R.string.site_coomer_description,
        accentColor = Color(0xFFFF4081),
        defaultUrls = listOf("https://coomerfans.com"),
        trailingSlash = false,
        cloudflareFronted = false,
        downloadFolder = "Coomer",
        checkInKey = "coomer",
        downloadGroupName = "Coomer",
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
        imageLoader: dagger.Lazy<CoomerImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = CoomerHomeRoute,
            videoRoute = { videoCode, resumePosition -> CoomerPostRoute(slug = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> CoomerSearchRoute(query = query) },
            navHost = { p ->
                CoomerNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CoomerSearchRoute()),
                    entry(
                        str(R.string.coomer_drawer_creators), R.drawable.ic_drawer_creator,
                        CoomerListRoute(CoomerConstants.SECTION_CREATORS.path, CoomerConstants.SECTION_CREATORS.title),
                    ),
                    entry(
                        str(R.string.coomer_drawer_favorited), R.drawable.ic_drawer_category,
                        CoomerListRoute(CoomerConstants.SECTION_FAVORITED.path, CoomerConstants.SECTION_FAVORITED.title),
                    ),
                    entry(
                        str(R.string.coomer_drawer_posts), R.drawable.ic_drawer_photos,
                        CoomerListRoute(CoomerConstants.SECTION_POSTS.path, CoomerConstants.SECTION_POSTS.title),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CoomerHistoryRoute),
                ),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.isEmpty() || (segs.size == 1 && segs[0] == "post-search") ->
                    r.keyword("q")?.let { SiteDeepLinkTarget.Search(it) }

                else -> CoomerConstants.slugFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { CoomerNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.coomer_settings_title,
                summaryRes = R.string.coomer_settings_summary,
                route = CoomerSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.coomer_photo_columns, R.string.coomer_viewer_tap,
        R.string.coomer_troubleshooting, R.string.coomer_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { CoomerNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerNetwork.get()
                    .streamRefererFor(code)
                mapOf(
                    "Referer" to referer,
                    "Origin" to com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerConstants.BASE_URL,
                )
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerRepo.instance()
                    .detail(code).getOrThrow()
                SiteStream(detail.videos.firstOrNull() ?: return@resolve null, "", detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
