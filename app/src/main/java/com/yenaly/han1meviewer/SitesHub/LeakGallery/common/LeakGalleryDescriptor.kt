package com.yenaly.han1meviewer.SitesHub.LeakGallery.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryNetwork
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryHistoryRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryHomeRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryListRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryNavHost
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryPostRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGallerySearchRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGallerySettingsRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of LeakGallery, contributed to the registry by `LeakGalleryModule`. */
object LeakGalleryDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.LEAKGALLERY,
        catalogKey = null,
        displayName = "LeakGallery",
        category = SiteCategory.CREATOR,
        logoRes = R.drawable.s_switch_leakgallery,
        descriptionRes = R.string.site_leakgallery_description,
        accentColor = Color(0xFF7C4DFF),
        defaultUrls = listOf("https://leakgallery.com"),
        trailingSlash = false,
        cloudflareFronted = false,
        downloadFolder = "LeakGallery",
        checkInKey = "leakgallery",
        downloadGroupName = "LeakGallery",
        playlistLongPress = false,
        playerSettings = true,
        gridColumnsSetting = false,
        cardDetailSetting = false,
        imageSetting = true,
        imageCardSetting = true,
        shortsCardSetting = false,
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        imageLoader: dagger.Lazy<LeakGalleryImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = LeakGalleryHomeRoute,
            videoRoute = { videoCode, resumePosition -> LeakGalleryPostRoute(slug = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> LeakGallerySearchRoute(query = query) },
            navHost = { p ->
                LeakGalleryNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, LeakGallerySearchRoute()),
                    entry(
                        str(R.string.leakgallery_drawer_trending), R.drawable.ic_drawer_explore,
                        LeakGalleryListRoute(LeakGalleryConstants.SECTION_TRENDING.path, LeakGalleryConstants.SECTION_TRENDING.title),
                    ),
                    entry(
                        str(R.string.leakgallery_drawer_photos), R.drawable.ic_drawer_photos,
                        LeakGalleryListRoute(LeakGalleryConstants.SECTION_PHOTOS.path, LeakGalleryConstants.SECTION_PHOTOS.title),
                    ),
                    entry(
                        str(R.string.leakgallery_drawer_videos), R.drawable.ic_drawer_channel,
                        LeakGalleryListRoute(LeakGalleryConstants.SECTION_VIDEOS.path, LeakGalleryConstants.SECTION_VIDEOS.title),
                    ),
                    entry(
                        str(R.string.leakgallery_drawer_models), R.drawable.ic_drawer_creator,
                        LeakGalleryListRoute(LeakGalleryConstants.SECTION_MODELS.path, LeakGalleryConstants.SECTION_MODELS.title),
                    ),
                    entry(
                        str(R.string.leakgallery_drawer_shorts), R.drawable.ic_drawer_shorts,
                        LeakGalleryListRoute(LeakGalleryConstants.SECTION_SHORTS.path, LeakGalleryConstants.SECTION_SHORTS.title),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, LeakGalleryHistoryRoute),
                ),
            ),
        )
            },
            rebuildNetwork = { LeakGalleryNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.leakgallery_settings_title,
                summaryRes = R.string.leakgallery_settings_summary,
                route = LeakGallerySettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGallerySettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.leakgallery_default_section, R.string.leakgallery_photo_columns,
        R.string.leakgallery_viewer_tap, R.string.leakgallery_troubleshooting,
        R.string.leakgallery_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { LeakGalleryNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryNetwork.get()
                    .streamRefererFor(code)
                mapOf(
                    "Referer" to referer,
                    "Origin" to com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryConstants.BASE_URL,
                )
            
},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryRepo.instance()
                    .detail(code).getOrThrow()
                SiteStream(
                    detail.mediaUrl.takeIf { detail.hasVideo } ?: return@resolve null, "",
                    detail.title, detail.coverUrl,
                )
            
},
            ),
        ),
    )
}
