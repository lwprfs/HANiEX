package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

private fun sectionIcon(key: String): ImageVector = when (key) {
    "subs" -> Icons.Filled.Subtitles
    "4k", "1080p", "hd" -> Icons.Filled.HighQuality
    else -> Icons.Filled.VideoLibrary
}

private fun indexIcon(key: String): ImageVector = when (key) {
    "tags-top", "tags-all" -> Icons.Filled.LocalOffer
    "actress" -> Icons.Filled.Person
    "actor" -> Icons.Filled.People
    "studio", "maker" -> Icons.Filled.Business
    "series" -> Icons.Filled.Movie
    else -> Icons.Filled.Category
}

@Composable
fun javGuruHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    val pages = buildList {
        add(
            SiteHubEntry(
                key = "most-watched",
                title = "Most Watched",
                icon = Icons.Filled.Whatshot,
                onClick = {
                    navigator.navigateSafely(
                        JavGuruListRoute("Most Watched", "path", JavGuruConstants.RANK_PATH)
                    )
                },
            )
        )
        add(
            SiteHubEntry(
                key = "filter",
                title = "Filter",
                icon = Icons.Filled.FilterList,
                onClick = {
                    navigator.navigateSafely(JavGuruListRoute("Filter", "path", "/category/jav"))
                },
            )
        )
        JavGuruConstants.INDEXES.forEach { index ->
            add(
                SiteHubEntry(
                    key = "index-${index.key}",
                    title = index.title,
                    icon = indexIcon(index.key),
                    onClick = {
                        navigator.navigateSafely(JavGuruIndexRoute(index.title, index.path, index.type))
                    },
                )
            )
        }
        JavGuruConstants.SECTIONS.filter { it.path.startsWith("/category/") }.forEach { section ->
            add(
                SiteHubEntry(
                    key = "section-${section.key}",
                    title = section.title,
                    icon = sectionIcon(section.key),
                    onClick = {
                        navigator.navigateSafely(JavGuruListRoute(section.title, "path", section.path))
                    },
                )
            )
        }
    }
    return standardSiteHubConfig(
        site = SiteType.JAVGURU,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(SiteHubSection(null, pages)),
        siteLibraryEntries = listOf(
            SiteHubEntry(
                key = "history",
                title = stringResource(R.string.javguru_history_title),
                subtitle = stringResource(R.string.javguru_history_summary),
                icon = Icons.Filled.History,
                onClick = { navigator.navigateSafely(JavGuruHistoryRoute) },
            ),
        ),
    )
}
