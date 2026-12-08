package com.yenaly.han1meviewer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderHomeRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderPostRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaHomeRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaSearchRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaVideoRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvHomeRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSearchRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvVideoRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirHomeRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryHomeRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirSearchRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberrySearchRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirVideoRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryVideoRoute
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.navigation.main.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.main.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.main.VideoRoute
import com.yenaly.han1meviewer.ui.navigation.site.SiteLibraryRoute
import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import com.yenaly.han1meviewer.ui.navigation.site.SiteSubscriptionRoute
import com.yenaly.han1meviewer.ui.screen.site.supportsSubscriptions

fun siteHomeKey(site: SiteType): NavKey = when (site) {
    SiteType.HANIME, SiteType.JAVCHU -> HomeRoute
    else -> com.yenaly.han1meviewer.sites.SiteRegistry.homeRoute(site) ?: HomeRoute
}

fun siteTopLevelKeys(site: SiteType): Set<NavKey> = buildSet {
    add(siteHomeKey(site))
    if (site.supportsSubscriptions()) add(SiteSubscriptionRoute)
    add(SiteLibraryRoute)
    add(SiteProfileRoute)
}

fun SiteType.isHanimeFamily(): Boolean = this == SiteType.HANIME || this == SiteType.JAVCHU

@Composable
fun rememberSiteNavigationState(site: SiteType): NavigationState =
    if (site.isHanimeFamily()) {
        rememberNavigationState(
            topLevelRoutes = setOf(
                HomeRoute,
                com.yenaly.han1meviewer.ui.navigation.main.SubscriptionRoute,
                com.yenaly.han1meviewer.ui.navigation.main.ContentLibraryRoute,
                com.yenaly.han1meviewer.ui.navigation.main.ProfileRoute,
            )
        )
    } else {
        rememberNavigationState(
            startRoute = siteHomeKey(site),
            topLevelRoutes = siteTopLevelKeys(site),
        )
    }

fun siteVideoKey(
    site: SiteType,
    videoCode: String,
    path: String? = null,
    resumePosition: Long = 0L,
    autoPlay: Boolean = false,
): NavKey = when (site) {
    SiteType.HANIME, SiteType.JAVCHU -> VideoRoute(videoCode)
    else -> com.yenaly.han1meviewer.sites.SiteRegistry
        .videoRoute(site, videoCode, path, resumePosition, autoPlay) ?: VideoRoute(videoCode)
}

fun siteSearchKey(site: SiteType, query: String?): NavKey = when (site) {
    SiteType.HANIME, SiteType.JAVCHU -> SearchRoute(query)
    else -> com.yenaly.han1meviewer.sites.SiteRegistry.searchRoute(site, query) ?: SearchRoute(query)
}
