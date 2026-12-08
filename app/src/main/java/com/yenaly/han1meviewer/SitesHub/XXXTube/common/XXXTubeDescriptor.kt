package com.yenaly.han1meviewer.SitesHub.XXXTube.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote.XXXTubeNetwork
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote.XXXTubeRepo
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeEntityRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeHomeRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeListRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeNavHost
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeSearchRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeSettingsRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** The only place where XXXTube's site data and behaviour are declared. */
object XXXTubeDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.XXXTUBE,
        displayName = "X-X-X.tube",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_x_x_x,
        descriptionRes = R.string.site_xxxtube_description,
        accentColor = Color(0xFFE53935),
        defaultUrls = listOf("https://x-x-x.tube"),
        cloudflareFronted = true,
        downloadFolder = "XXXTube",
        checkInKey = "xxxtube",
        supportsSubscriptions = true,
    )

    fun create(
        network: dagger.Lazy<XXXTubeNetwork>,
        imageLoader: dagger.Lazy<XXXTubeImageLoader>,
        repo: dagger.Lazy<XXXTubeRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = XXXTubeHomeRoute,
            videoRoute = { code, resume -> XXXTubeVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> XXXTubeSearchRoute(query = query) },
            navHost = { p ->
                XXXTubeNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, XXXTubeSearchRoute()),
                            d.entry(d.str(R.string.xxxtube_models), R.drawable.baseline_grid_24, XXXTubeEntityRoute("models")),
                            d.entry(d.str(R.string.xxxtube_categories), R.drawable.baseline_grid_24, XXXTubeEntityRoute("categories")),
                            d.entry("Top Rated", R.drawable.baseline_grid_24, XXXTubeListRoute("Top Rated", "/videos/?by=rating")),
                            d.entry("Most Viewed", R.drawable.baseline_grid_24, XXXTubeListRoute("Most Viewed", "/videos/?by=video_viewed")),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, XXXTubeHistoryRoute)),
                    ),
                )
            },
            deepLink = { r ->
                XXXTubeConstants.codeFromPath(r.encodedPath)?.let { SiteDeepLinkTarget.Video(it) }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.xxxtube_settings_playback_title,
                summaryRes = R.string.xxxtube_settings_playback_summary,
                route = XXXTubeSettingsRoute,
                resetDefaults = { XXXTubeSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.xxxtube_home_sections,
                    R.string.xxxtube_troubleshooting,
                    R.string.xxxtube_reset_defaults,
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
