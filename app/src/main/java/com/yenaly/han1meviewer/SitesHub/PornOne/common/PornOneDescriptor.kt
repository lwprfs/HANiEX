package com.yenaly.han1meviewer.SitesHub.PornOne.common

import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneShortsRoute
import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneNetwork
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneRepo
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneEntityRoute
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneHomeRoute
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneNavHost
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneSearchRoute
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneSettingsRoute
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object PornOneDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.PORNONE,
        displayName = "PornOne",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_pornone,
        descriptionRes = R.string.site_pornone_description,
        accentColor = Color(0xFFD32F2F),
        defaultUrls = listOf("https://pornone.com"),
        cloudflareFronted = true,
        downloadFolder = "PornOne",
        checkInKey = "pornone",
        supportsSubscriptions = true,
        usesPagesTab = true,
        shortsCardSetting = false,
    )

    fun create(
        network: dagger.Lazy<PornOneNetwork>,
        imageLoader: dagger.Lazy<PornOneImageLoader>,
        repo: dagger.Lazy<PornOneRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = PornOneHomeRoute,
            videoRoute = { code, resume -> PornOneVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> PornOneSearchRoute(query = query) },
            navHost = { p ->
                PornOneNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                listOf(
                    SiteDrawerSection(
                        d.browseTitle,
                        listOf(
                            d.home,
                            d.checkIn,
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, PornOneSearchRoute()),
                            d.entry(d.str(R.string.pornone_shorts), R.drawable.baseline_grid_24, PornOneShortsRoute),
                            d.entry(d.str(R.string.pornone_models), R.drawable.baseline_grid_24, PornOneEntityRoute("pornstars")),
                            d.entry(d.str(R.string.pornone_categories), R.drawable.baseline_grid_24, PornOneEntityRoute("categories")),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, PornOneHistoryRoute)),
                    ),
                )
            },
            deepLink = { r ->
                val keyword = r.keyword("q")
                if (r.segments.firstOrNull() == "search" && keyword != null) {
                    SiteDeepLinkTarget.Search(keyword)
                } else {
                    PornOneConstants.codeFromPath(r.encodedPath)?.let { SiteDeepLinkTarget.Video(it) }
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.pornone_settings_playback_title,
                summaryRes = R.string.pornone_settings_playback_summary,
                route = PornOneSettingsRoute,
                resetDefaults = { PornOneSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.pornone_home_sections,
                    R.string.pornone_troubleshooting,
                    R.string.pornone_reset_defaults,
                ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
                client = { network.get().sharedOkHttpClient },
                headers = { code -> mapOf("Referer" to network.get().streamRefererFor(code)) },
                resolveStream = { code ->
                    val detail = repo.get().detail(code).getOrThrow()
                    detail.sources.maxByOrNull { it.height }?.let {
                        SiteStream(it.url, it.label, detail.title, detail.coverUrl)
                    }
                },
            ),
        ),
    )
}
