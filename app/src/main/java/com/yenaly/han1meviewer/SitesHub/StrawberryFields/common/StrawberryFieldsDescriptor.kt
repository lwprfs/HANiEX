package com.yenaly.han1meviewer.SitesHub.StrawberryFields.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsNetwork
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsHomeRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsListRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsNavHost
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsPostRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsSearchRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsSettingsRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

/** Site data and behaviour of StrawberryFields, contributed to the registry by `StrawberryFieldsModule`. */
object StrawberryFieldsDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.STRAWBERRYFIELDS,
        displayName = "Strawberry Fields",
        category = SiteCategory.GALLERY_COSPLAY,
        logoRes = R.drawable.s_switch_strawberryfields,
        descriptionRes = R.string.site_strawberryfields_description,
        accentColor = Color(0xFFD32F4F),
        defaultUrls = listOf("https://www.strawberry-fields.org"),
        trailingSlash = false,
        cloudflareFronted = false,
        downloadFolder = "StrawberryFields",
        checkInKey = "strawberryfields",
        downloadGroupName = "Strawberry Fields",
        playlistLongPress = true,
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
        imageLoader: dagger.Lazy<StrawberryFieldsImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = StrawberryFieldsHomeRoute,
            videoRoute = { videoCode, resumePosition -> StrawberryFieldsPostRoute(slug = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> StrawberryFieldsSearchRoute(query = query) },
            navHost = { p ->
                StrawberryFieldsNavHost(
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
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, StrawberryFieldsSearchRoute()),
                    entry(
                        str(R.string.strawberryfields_drawer_videos), R.drawable.ic_drawer_photos,
                        StrawberryFieldsListRoute(StrawberryFieldsConstants.SECTION_VIDEOS.path, StrawberryFieldsConstants.SECTION_VIDEOS.title),
                    ),
                    entry(
                        str(R.string.strawberryfields_drawer_models), R.drawable.ic_drawer_creator,
                        StrawberryFieldsListRoute(StrawberryFieldsConstants.SECTION_MODELS.path, StrawberryFieldsConstants.SECTION_MODELS.title),
                    ),
                    entry(
                        str(R.string.strawberryfields_drawer_trending_sets), history,
                        StrawberryFieldsListRoute(StrawberryFieldsConstants.SECTION_TRENDING_SETS.path, StrawberryFieldsConstants.SECTION_TRENDING_SETS.title),
                    ),
                    entry(
                        str(R.string.strawberryfields_drawer_trending_videos), R.drawable.ic_drawer_label,
                        StrawberryFieldsListRoute(StrawberryFieldsConstants.SECTION_TRENDING_VIDEOS.path, StrawberryFieldsConstants.SECTION_TRENDING_VIDEOS.title),
                    ),
                    entry(
                        str(R.string.strawberryfields_drawer_top_sets), R.drawable.ic_drawer_category,
                        StrawberryFieldsListRoute(StrawberryFieldsConstants.SECTION_TOP_SETS.path, StrawberryFieldsConstants.SECTION_TOP_SETS.title),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, StrawberryFieldsHistoryRoute),
                ),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                StrawberryFieldsConstants.slugFromHref(url.toString())?.let { SiteDeepLinkTarget.Video(it) }
            },
            rebuildNetwork = { StrawberryFieldsNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.strawberryfields_settings_title,
                summaryRes = R.string.strawberryfields_settings_summary,
                route = StrawberryFieldsSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.strawberryfields_photo_columns,
        R.string.strawberryfields_viewer_tap,
        R.string.strawberryfields_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { StrawberryFieldsNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsNetwork.get()
                    .streamRefererFor(code)
                mapOf(
                    "Referer" to referer,
                    "Origin" to referer.trimEnd('/'),
                )
            
},
resolveStream = resolve@{ code ->
                val repo = com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsRepo.instance()
                val detail = repo.detail(code).getOrThrow()
                for (ref in detail.videos) {
                    val stream = try {
                        val embed = ref.url.ifBlank { repo.embedFor(detail, ref.mirrorId) }
                        com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsStreamResolver.instance()
                            .resolve(embed, detail.pageUrl)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.w("StrawberryFieldsDescriptor", "mirror failed", e)
                        continue
                    }
                    com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return@resolve SiteStream(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                return@resolve null
            
},
            ),
        ),
    )
}
