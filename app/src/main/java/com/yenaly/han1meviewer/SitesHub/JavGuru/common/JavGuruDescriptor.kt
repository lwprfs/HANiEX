package com.yenaly.han1meviewer.SitesHub.JavGuru.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruHistoryRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruHomeRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruIndexRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruListRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruNavHost
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruSettingsRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of JavGuru, contributed to the registry by `JavGuruModule`. */
object JavGuruDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.JAVGURU,
        displayName = "JavGuru",
        category = SiteCategory.JAV,
        logoRes = R.drawable.s_switch_javguru,
        descriptionRes = R.string.site_javguru_description,
        accentColor = Color(0xFFC62828),
        defaultUrls = listOf("https://jav.guru"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "JavGuru",
        checkInKey = "javguru",
        downloadGroupName = "JavGuru",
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
        imageLoader: dagger.Lazy<JavGuruImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = JavGuruHomeRoute,
            videoRoute = { videoCode, resumePosition -> JavGuruVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> JavGuruSearchRoute(query = query) },
            navHost = { p ->
                JavGuruNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, JavGuruSearchRoute()),
                ) + JavGuruConstants.SECTIONS.drop(1).map {
                    entry(it.title, R.drawable.baseline_grid_24, JavGuruListRoute(it.title, "path", it.path))
                } + JavGuruConstants.INDEXES.map {
                    entry(it.title, R.drawable.baseline_grid_24, JavGuruIndexRoute(it.title, it.path, it.type))
                },
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, JavGuruHistoryRoute)),
            ),
        )
            },
            rebuildNetwork = { JavGuruNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.javguru_settings_playback_title,
                summaryRes = R.string.javguru_settings_playback_summary,
                route = JavGuruSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.javguru_pref_quality, R.string.javguru_auto_fallback,
        R.string.javguru_subtitles, R.string.javguru_subtitle_language,
        R.string.javguru_subtitle_translate, R.string.javguru_troubleshooting,
        R.string.javguru_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { JavGuruNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo.instance()
                    .detail(code).getOrThrow()
                for (server in detail.servers) {
                    val stream = try {
                        com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruStreamResolver.instance()
                            .resolve(detail, server).firstOrNull()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.w("JavGuruDescriptor", "server ${server.name} failed", e)
                        null
                    } ?: continue
                    com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return@resolve SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                return@resolve null
            
},
            ),
        ),
    )
}
