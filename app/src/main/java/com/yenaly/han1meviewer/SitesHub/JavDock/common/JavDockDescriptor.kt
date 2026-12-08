package com.yenaly.han1meviewer.SitesHub.JavDock.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockHomeRoute
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockNavHost
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of JavDock, contributed to the registry by `JavDockModule`. */
object JavDockDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.JAVDOCK,
        displayName = "JavDock",
        category = SiteCategory.JAV,
        logoRes = R.drawable.s_switch_javdock,
        descriptionRes = R.string.site_javdock_description,
        accentColor = Color(0xFF1E88E5),
        defaultUrls = listOf("https://www.javdock.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "JavDock",
        checkInKey = "javdock",
        downloadGroupName = "JavDock",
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
        imageLoader: dagger.Lazy<JavDockImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = JavDockHomeRoute,
            videoRoute = { videoCode, resumePosition -> JavDockVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> JavDockSearchRoute(query = query) },
            navHost = { p ->
                JavDockNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockSearchRoute()),
                    entry(str(R.string.javdock_pornstars), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockEntityRoute("pornstars")),
                    entry(str(R.string.javdock_studios), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockEntityRoute("studios")),
                    entry(str(R.string.javdock_categories), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockEntityRoute("categories")),
                ) + com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants.SECTIONS.map {
                    entry(
                        it.title,
                        R.drawable.baseline_grid_24,
                        com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockListRoute(it.title, it.path),
                    )
                },
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockHistoryRoute)),
            ),
        )
            },
            rebuildNetwork = { JavDockNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.javdock_settings_playback_title,
                summaryRes = R.string.javdock_settings_playback_summary,
                route = com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.javdock_home_sections, R.string.javdock_troubleshooting,
        R.string.javdock_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { JavDockNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))
            
},
resolveStream = resolve@{ code ->
                val javDock = com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockStreamResolver.instance()
                val detail = com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockRepo
                    .detail(code).getOrThrow()
                var stream: com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockStream? = null
                for (playerUrl in javDock.playerUrls(detail)) {
                    stream = javDock.resolve(detail, playerUrl).firstOrNull()
                    if (stream != null) break
                }
                val found = stream ?: return@resolve null
                com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork.get()
                    .rememberStreamReferer(code, found.referer)
                SiteStream(found.url, found.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
