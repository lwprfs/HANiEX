package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeNetwork
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeRepo
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeHomeRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeListRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeNavHost
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeSearchRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeSettingsRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory

/**
 * The only place where CosplayPornTube's site data and behaviour are declared. Contributed to the
 * registry from `CosplayPornTubeModule`; the shared files (network profiles, switcher, categories,
 * logo, folders, check-in key, layout flags, Pages tab, navigation, drawer, deep links, network
 * rebuild, image loader, settings rows, history, downloads) read it through `SiteRegistry`.
 *
 * [descriptor] is the data-only part (used by unit tests); [create] adds the behaviour, whose
 * collaborators are Hilt [dagger.Lazy]s so nothing heavy is built at start-up.
 */
object CosplayPornTubeDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.COSPLAYPORNTUBE,
        displayName = "CosplayPornTube",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_cosplayporntube,
        descriptionRes = R.string.site_cosplayporntube_description,
        accentColor = Color(0xFFEC407A),
        defaultUrls = listOf("https://cosplayporntube.com"),
        cloudflareFronted = true,
        downloadFolder = "CosplayPornTube",
        checkInKey = "cosplayporntube",
        supportsSubscriptions = true,
        usesPagesTab = true,
        imageSetting = true,
        playlistLongPress = true,
    )

    fun create(
        network: dagger.Lazy<CosplayPornTubeNetwork>,
        imageLoader: dagger.Lazy<CosplayPornTubeImageLoader>,
        repo: dagger.Lazy<CosplayPornTubeRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = CosplayPornTubeHomeRoute,
            videoRoute = { code, resume ->
                CosplayPornTubeVideoRoute(videoCode = code, resumePosition = resume)
            },
            searchRoute = { query -> CosplayPornTubeSearchRoute(query = query) },
            navHost = { p ->
                CosplayPornTubeNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                listOf(
                    com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection(
                        d.browseTitle,
                        listOf(
                            d.home,
                            d.checkIn,
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, CosplayPornTubeSearchRoute()),
                            d.entry("Newest", R.drawable.baseline_grid_24, CosplayPornTubeListRoute("Newest", "/?orderby=date")),
                            d.entry("Most Popular", R.drawable.baseline_grid_24, CosplayPornTubeListRoute("Most Popular", "/?orderby=views")),
                        ) + CosplayPornTubeConstants.CATEGORY_PAGES.map { page ->
                            d.entry(page.title, R.drawable.baseline_grid_24, CosplayPornTubeListRoute(page.title, page.path))
                        },
                    ),
                    com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, CosplayPornTubeHistoryRoute)),
                    ),
                )
            },
            deepLink = { r ->
                when {
                    r.segments.isEmpty() -> r.keyword("s")?.let { SiteDeepLinkTarget.Search(it) }
                    else -> CosplayPornTubeConstants.codeFromPath(r.encodedPath)
                        ?.let { SiteDeepLinkTarget.Video(it) }
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.cosplayporntube_settings_playback_title,
                summaryRes = R.string.cosplayporntube_settings_playback_summary,
                route = CosplayPornTubeSettingsRoute,
                resetDefaults = { CosplayPornTubeSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.cosplayporntube_home_sections,
                    R.string.cosplayporntube_troubleshooting,
                    R.string.cosplayporntube_reset_defaults,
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
