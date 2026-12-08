package com.yenaly.han1meviewer.SitesHub.Wumaobi.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiNetwork
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiHomeRoute
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiNavHost
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiSearchRoute
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiSettingsRoute
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of Wumaobi, contributed to the registry by `WumaobiModule`. */
object WumaobiDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.WUMAOBI,
        catalogKey = null,
        displayName = "Wumaobi",
        category = SiteCategory.JAV,
        logoRes = R.drawable.s_switch_wumaobi,
        descriptionRes = R.string.site_wumaobi_description,
        accentColor = Color(0xFFFF7043),
        defaultUrls = listOf(
                    "https://wumaobi.com",
                    "https://baihuse.com",
                    "https://paipancon.com",
                    "https://shavedjav.com",
                ),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Wumaobi",
        checkInKey = "wumaobi",
        downloadGroupName = "Wumaobi",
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
        imageLoader: dagger.Lazy<WumaobiImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = WumaobiHomeRoute,
            videoRoute = { videoCode, resumePosition -> WumaobiVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> WumaobiSearchRoute(query = query) },
            navHost = { p ->
                WumaobiNavHost(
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
        run {
            val wmbLoggedIn = com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiAuth.instance().isLoggedIn
            listOf(
                SiteDrawerSection(
                    browse,
                    listOf(
                        home,
                        checkIn,
                        entry(str(R.string.search), R.drawable.ic_baseline_search_24, com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiSearchRoute()),
                        entry(str(R.string.wumaobi_tags), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiBrowseRoute("tags")),
                        entry(str(R.string.wumaobi_models), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiBrowseRoute("actress")),
                        entry(str(R.string.wumaobi_series), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiBrowseRoute("series")),
                    ),
                ),
                SiteDrawerSection(
                    library,
                    listOf(
                        gatedEntry(
                            str(R.string.wumaobi_favorites), R.drawable.ic_baseline_favorite_24,
                            com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiFavoritesRoute, wmbLoggedIn, com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiAccountRoute,
                        ),
                        entry(str(R.string.watch_history), history, com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiHistoryRoute),
                    ),
                ),
                SiteDrawerSection(
                    account,
                    listOf(
                        entry(str(R.string.wumaobi_account_title), R.drawable.ic_baseline_person_24, com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiAccountRoute),
                    ),
                ),
            )
        }
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.size >= 2 && segs[0] == "search" -> SiteDeepLinkTarget.Search(segs[1].trim())
                else -> WumaobiConstants.codeFromUrl(path)?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { WumaobiNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.wumaobi_settings_playback_title,
                summaryRes = R.string.wumaobi_settings_playback_summary,
                route = WumaobiSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.wumaobi_home_sections, R.string.wumaobi_pref_quality,
        R.string.wumaobi_troubleshooting, R.string.wumaobi_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { WumaobiNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer, "Origin" to referer.trimEnd('/'))
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiRepo
                    .detail(code).getOrThrow()
                val high = com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiSettings
                    .preferredQuality == "High"
                val source = detail.sources.firstOrNull { it.hq == high }
                    ?: detail.sources.firstOrNull() ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)
            
},
            ),
        ),
    )
}
