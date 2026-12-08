package com.yenaly.han1meviewer.SitesHub.JavMost.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostHistoryRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostHomeRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostListRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostNavHost
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostSettingsRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of JavMost, contributed to the registry by `JavMostModule`. */
object JavMostDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.JAVMOST,
        displayName = "JavMost",
        category = SiteCategory.JAV,
        logoRes = R.drawable.s_switch_javmost,
        descriptionRes = R.string.site_javmost_description,
        accentColor = Color(0xFFE53935),
        defaultUrls = listOf("https://www.javmost.ws"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "JavMost",
        checkInKey = "javmost",
        downloadGroupName = "JavMost",
        playlistLongPress = true,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = true,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        supportsSubscriptions = false,
        usesPagesTab = false,
    )

    fun create(
        imageLoader: dagger.Lazy<JavMostImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = JavMostHomeRoute,
            videoRoute = { videoCode, resumePosition -> JavMostVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> JavMostSearchRoute(query = query) },
            navHost = { p ->
                JavMostNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, JavMostSearchRoute()),
                ) + JavMostConstants.SECTIONS.drop(1).map {
                    entry(it.title, R.drawable.baseline_grid_24, JavMostListRoute(it.title, it.type, it.group))
                },
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, JavMostHistoryRoute)),
            ),
        )
            },
            rebuildNetwork = { JavMostNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.javmost_settings_playback_title,
                summaryRes = R.string.javmost_settings_playback_summary,
                route = JavMostSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.javmost_pref_quality, R.string.javmost_auto_fallback,
        R.string.javmost_subtitles, R.string.javmost_subtitle_language,
        R.string.javmost_subtitle_translate, R.string.javmost_troubleshooting,
        R.string.javmost_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { JavMostNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostRepo
                    .detail(code).getOrThrow()
                for (server in detail.servers) {
                    val stream = try {
                        com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostStreamResolver.instance()
                            .resolve(detail, server).firstOrNull()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.w("JavMostDescriptor", "server ${server.name} failed", e)
                        null
                    } ?: continue
                    com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return@resolve SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                return@resolve null
            
},
            ),
        ),
    )
}
