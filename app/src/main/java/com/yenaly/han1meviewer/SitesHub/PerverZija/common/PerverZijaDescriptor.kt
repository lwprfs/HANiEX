package com.yenaly.han1meviewer.SitesHub.PerverZija.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaHomeRoute
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaNavHost
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaSearchRoute
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of PerverZija, contributed to the registry by `PerverZijaModule`. */
object PerverZijaDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.PERVERZIJA,
        displayName = "PerverZija",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_perverzija,
        descriptionRes = R.string.site_perverzija_description,
        accentColor = Color(0xFFD81B60),
        defaultUrls = listOf("https://tube.perverzija.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "PerverZija",
        checkInKey = "perverzija",
        downloadGroupName = "PerverZija",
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
        imageLoader: dagger.Lazy<PerverZijaImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = PerverZijaHomeRoute,
            videoRoute = { videoCode, resumePosition -> PerverZijaVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> PerverZijaSearchRoute(query = query) },
            navHost = { p ->
                PerverZijaNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaSearchRoute()),
                ) + com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants.SECTIONS.drop(1).map {
                    entry(
                        it.title,
                        R.drawable.baseline_grid_24,
                        com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaListRoute(it.title, it.path),
                    )
                } + listOf(
                    entry(str(R.string.perverzija_studios), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaBrowseRoute("studios")),
                    entry(str(R.string.perverzija_stars), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaBrowseRoute("stars")),
                    entry(str(R.string.perverzija_tags), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaBrowseRoute("tags")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaHistoryRoute)),
            ),
        )
            },
            rebuildNetwork = { PerverZijaNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.perverzija_settings_playback_title,
                summaryRes = R.string.perverzija_settings_playback_summary,
                route = com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.perverzija_home_sections, R.string.perverzija_pref_quality,
        R.string.perverzija_troubleshooting, R.string.perverzija_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { PerverZijaNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
                    .detail(code).getOrThrow()
                val stream = com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
                    .streams(detail).firstOrNull() ?: return@resolve null
                com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
