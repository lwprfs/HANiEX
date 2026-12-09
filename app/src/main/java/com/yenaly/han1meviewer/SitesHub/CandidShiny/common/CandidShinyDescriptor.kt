package com.yenaly.han1meviewer.SitesHub.CandidShiny.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote.CandidShinyNetwork
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinyCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinyHistoryRoute
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinyHomeRoute
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinyListRoute
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinyNavHost
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinySearchRoute
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinySettingsRoute
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinyVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object CandidShinyDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.CANDIDSHINY,
        displayName = "CandidShiny",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_candishiny,
        descriptionRes = R.string.site_candidshiny_description,
        accentColor = Color(0xFFFB9C0E),
        defaultUrls = listOf("https://candidshiny.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "CandidShiny",
        checkInKey = "candidshiny",
        downloadGroupName = "CandidShiny",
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
        imageLoader: dagger.Lazy<CandidShinyImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = CandidShinyHomeRoute,
            videoRoute = { videoCode, resumePosition -> CandidShinyVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> CandidShinySearchRoute(query = query) },
            navHost = { p ->
                CandidShinyNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CandidShinySearchRoute()),
                    entry("Best", R.drawable.baseline_grid_24, CandidShinyListRoute("Best", "/best/")),
                    entry("New", R.drawable.baseline_grid_24, CandidShinyListRoute("New", "/new/")),
                    entry("Shorts", R.drawable.baseline_grid_24, CandidShinyListRoute("Shorts", "/shorts/")),
                    entry(str(R.string.candidshiny_categories), R.drawable.baseline_grid_24, CandidShinyCategoriesRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, CandidShinyHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                // Only `/{cat}-{ID4}` video pages; /categories/, /best/, /{cat}/archive give null.
                CandidShinyConstants.codeFromUrl(r.url.toString())?.let { SiteDeepLinkTarget.Video(it) }
            },
            rebuildNetwork = { CandidShinyNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.candidshiny_settings_playback_title,
                summaryRes = R.string.candidshiny_settings_playback_summary,
                route = CandidShinySettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinySettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.candidshiny_home_sections, R.string.candidshiny_troubleshooting,
        R.string.candidshiny_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { CandidShinyNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote.CandidShinyNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer)

},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote.CandidShinyRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)

},
            ),
        ),
    )
}
