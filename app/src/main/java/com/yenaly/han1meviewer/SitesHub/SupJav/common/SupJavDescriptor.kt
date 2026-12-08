package com.yenaly.han1meviewer.SitesHub.SupJav.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavNetwork
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavHistoryRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavHomeRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavNavHost
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavSearchRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavSettingsRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of SupJav, contributed to the registry by `SupJavModule`. */
object SupJavDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.SUPJAV,
        catalogKey = null,
        displayName = "SupJav",
        category = SiteCategory.JAV,
        logoRes = R.drawable.s_switch_supjav,
        descriptionRes = R.string.site_supjav_description,
        accentColor = Color(0xFF5E35B1),
        defaultUrls = listOf("https://supjav.com", "https://supjav.fun"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "SupJav",
        checkInKey = "supjav",
        downloadGroupName = "SupJav",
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
        imageLoader: dagger.Lazy<SupJavImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = SupJavHomeRoute,
            videoRoute = { videoCode, resumePosition -> SupJavVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> SupJavSearchRoute(query = query) },
            navHost = { p ->
                SupJavNavHost(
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
                fun gatedEntry(
                    title: String,
                    icon: Int,
                    route: androidx.navigation3.runtime.NavKey,
                    signedIn: Boolean,
                    loginRoute: androidx.navigation3.runtime.NavKey,
                ) = com.yenaly.han1meviewer.ui.screen.main.SiteDrawerEntry(title, icon, locked = !signedIn) { nav ->
                    nav.navigateSafely(if (signedIn) route else loginRoute)
                }
        listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, SupJavSearchRoute()),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, SupJavHistoryRoute)),
            ),
        )
            },
            rebuildNetwork = { SupJavNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.supjav_settings_playback_title,
                summaryRes = R.string.supjav_settings_playback_summary,
                route = SupJavSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.supjav_pref_quality, R.string.supjav_auto_fallback, R.string.supjav_servers,
        R.string.supjav_site_language, R.string.supjav_subtitles,
        R.string.supjav_subtitle_language, R.string.supjav_subtitle_translate,
        R.string.supjav_troubleshooting, R.string.supjav_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { SupJavNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))
            
},
resolveStream = resolve@{ code ->
                val settings = com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavSettings
                val supported = com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
                    .SUPPORTED_SERVERS
                val detail = com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavRepo
                    .detail(code).getOrThrow()
                val usable = detail.servers.filter { server ->
                    supported.any { it.equals(server.name, ignoreCase = true) }
                }
                val ordered = usable.filter { settings.isServerEnabled(it.name) }
                    .ifEmpty { usable }
                    .sortedBy { settings.serverRank(it.name) }
                for (server in ordered) {
                    val stream = try {
                        com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavStreamResolver.instance()
                            .resolve(server).firstOrNull()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.w("SupJavDescriptor", "server ${server.name} failed", e)
                        null
                    } ?: continue
                    com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return@resolve SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                return@resolve null
            
},
            ),
        ),
    )
}
