package com.yenaly.han1meviewer.ui.screen.main

import com.yenaly.han1meviewer.ui.navigation.settings.siteSettingsLabel
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSavedRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvPlaylistsRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSiteHistoryRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvLoginRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderAccountRoute
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.browse.RedGifsUsersMode
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsFeedRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsLoginRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsImagesRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsNichesRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsSearchRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsUsersRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderCookiesRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderLoginRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirAccountSettingsRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryAccountSettingsRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirCookieRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryCookieRoute
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlBrowseRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlSearchRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaSearchRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.GifDownloadsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.ImageDownloadsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.UnifiedHistoryRoute
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderFollowedCommunitiesRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSavedRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaAccountRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaLibraryRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLibraryTab
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaPlaylistsRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaRecentEpisodesRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaUpcomingRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvHistoryRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirAnnouncementsRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryAnnouncementsRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirChatRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryChatRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberrySearchRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirPicturesRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirTagsIndexRoute
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.DailyCheckInRoute
import com.yenaly.han1meviewer.ui.navigation.main.DownloadRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderImageFolderRoute

data class SiteDrawerEntry(
    val title: String,
    val iconRes: Int,
    val locked: Boolean = false,
    val onClick: (Navigator) -> Unit,
)

private fun entry(title: String, icon: Int, route: NavKey) =
    SiteDrawerEntry(title, icon) { nav -> nav.navigateSafely(route) }

private fun gatedEntry(
    title: String,
    icon: Int,
    route: NavKey,
    loggedIn: Boolean,
    loginRoute: NavKey,
) = SiteDrawerEntry(title, icon, locked = !loggedIn) { nav ->
    nav.navigateSafely(if (loggedIn) route else loginRoute)
}

data class SiteDrawerSection(val title: String, val entries: List<SiteDrawerEntry>)

fun siteDrawerSections(context: Context, site: SiteType, loggedIn: Boolean): List<SiteDrawerSection> {
    fun str(res: Int) = context.getString(res)
    val home = SiteDrawerEntry(str(R.string.home_page), R.drawable.ic_baseline_home_24) {
        NavigationManager.navigateToHome()
    }
    val checkIn = SiteDrawerEntry(str(R.string.has_mastur), R.drawable.ic_baseline_check_circle_24) {
        it.navigateSafely(DailyCheckInRoute)
    }
    val history = R.drawable.ic_baseline_history_24
    val browse = str(R.string.site_drawer_section_browse)
    val library = str(R.string.site_drawer_section_library)
    val account = str(R.string.site_drawer_section_account)
    return when (site) {
        SiteType.MISSAV -> listOf(
            SiteDrawerSection(browse, listOf(home, checkIn)),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, MissAvHistoryRoute),
                    gatedEntry(str(R.string.missav_acc_saved), R.drawable.ic_drawer_bookmark, MissAvSavedRoute(0), loggedIn, MissAvLoginRoute),
                    gatedEntry(str(R.string.missav_acc_saved_actresses), R.drawable.ic_baseline_favorite_24, MissAvSavedRoute(1), loggedIn, MissAvLoginRoute),
                    gatedEntry(str(R.string.missav_acc_playlists), R.drawable.baseline_format_list_bulleted_24, MissAvPlaylistsRoute, loggedIn, MissAvLoginRoute),
                    gatedEntry(str(R.string.missav_acc_site_history), history, MissAvSiteHistoryRoute, loggedIn, MissAvLoginRoute),
                ),
            ),
        )

        SiteType.HENTAIMAMA -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.drawer_recent_episodes), R.drawable.ic_baseline_update_24, HentaiMamaRecentEpisodesRoute),
                    entry(str(R.string.drawer_upcoming), R.drawable.ic_baseline_access_time_24, HentaiMamaUpcomingRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, HentaiMamaHistoryRoute),
                    entry(str(R.string.play_list), R.drawable.baseline_format_list_bulleted_24, HentaiMamaPlaylistsRoute),
                    gatedEntry(str(R.string.hm_acc_fav_series), R.drawable.ic_baseline_favorite_24, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.SERIES.name), loggedIn, HentaiMamaAccountRoute),
                    gatedEntry(str(R.string.hm_acc_fav_episodes), R.drawable.ic_baseline_favorite_24, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.EPISODES.name), loggedIn, HentaiMamaAccountRoute),
                    gatedEntry(str(R.string.hm_acc_my_playlists), R.drawable.baseline_format_list_bulleted_24, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.PLAYLISTS.name), loggedIn, HentaiMamaAccountRoute),
                    gatedEntry(str(R.string.hm_acc_cloud_history), history, HentaiMamaLibraryRoute(HentaiMamaLibraryTab.HISTORY.name), loggedIn, HentaiMamaAccountRoute),
                    entry(str(R.string.hm_acc_title), R.drawable.ic_baseline_person_24, HentaiMamaAccountRoute),
                ),
            ),
        )

        SiteType.ONAIR -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.drawer_tags), R.drawable.ic_drawer_label, OnAirTagsIndexRoute),
                    entry(str(R.string.drawer_pictures), R.drawable.ic_baseline_image_24, OnAirPicturesRoute),
                    entry(str(R.string.drawer_chat), R.drawable.baseline_forum_24, OnAirChatRoute),
                    entry(str(R.string.announcement), R.drawable.ic_baseline_newspaper_24, OnAirAnnouncementsRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, OnAirHistoryRoute)),
            ),
            SiteDrawerSection(
                account,
                buildList {
                    add(entry(str(R.string.drawer_cookies_sign_in), R.drawable.ic_baseline_cookie_24, OnAirCookieRoute))
                    add(gatedEntry(str(R.string.drawer_account_session), R.drawable.ic_baseline_person_24, OnAirAccountSettingsRoute, loggedIn, OnAirCookieRoute))
                },
            ),
        )

        SiteType.STRAWBERRY -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, StrawberrySearchRoute()),
                    entry(str(R.string.drawer_chat), R.drawable.baseline_forum_24, StrawberryChatRoute),
                    entry(str(R.string.announcement), R.drawable.ic_baseline_newspaper_24, StrawberryAnnouncementsRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, StrawberryHistoryRoute)),
            ),
            SiteDrawerSection(
                account,
                buildList {
                    add(entry(str(R.string.drawer_cookies_sign_in), R.drawable.ic_baseline_cookie_24, StrawberryCookieRoute))
                    add(gatedEntry(str(R.string.drawer_account_session), R.drawable.ic_baseline_person_24, StrawberryAccountSettingsRoute, loggedIn, StrawberryCookieRoute))
                },
            ),
        )

        SiteType.FAPFOLDER -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, FapFolderSearchRoute()),
                    entry(str(R.string.drawer_search_history), R.drawable.ic_drawer_search_history, FapFolderSearchHistoryRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, FapFolderHistoryRoute),
                    gatedEntry(str(R.string.saved), R.drawable.ic_drawer_bookmark, FapFolderSavedRoute, loggedIn, FapFolderLoginRoute),
                    entry(str(R.string.drawer_downloaded_photos), R.drawable.ic_baseline_image_24, FapFolderImageFolderRoute),
                    gatedEntry(str(R.string.drawer_followed_communities), R.drawable.ic_drawer_groups, FapFolderFollowedCommunitiesRoute, loggedIn, FapFolderLoginRoute),
                ),
            ),
            SiteDrawerSection(
                account,
                buildList {
                    if (!loggedIn) add(entry(str(R.string.login), R.drawable.ic_baseline_unlock_24, FapFolderLoginRoute))
                    add(gatedEntry(str(R.string.site_my_account), R.drawable.ic_baseline_person_24, FapFolderAccountRoute, loggedIn, FapFolderLoginRoute))
                    add(entry(str(R.string.cookies_label), R.drawable.ic_baseline_cookie_24, FapFolderCookiesRoute))
                },
            ),
        )

        SiteType.REDGIFS -> {
            val rgLoggedIn = RedGifsAuth.instance().isLoggedIn
            listOf(
                SiteDrawerSection(
                    browse,
                    listOf(
                        home,
                        checkIn,
                        entry(str(R.string.search), R.drawable.ic_baseline_search_24, RedGifsSearchRoute()),
                        entry(str(R.string.redgifs_niches), R.drawable.baseline_grid_24, RedGifsNichesRoute()),
                        entry(str(R.string.redgifs_tab_images), R.drawable.baseline_grid_24, RedGifsImagesRoute),
                        entry(
                            str(R.string.redgifs_creators), R.drawable.ic_video_person_24,
                            RedGifsUsersRoute(RedGifsUsersMode.CREATORS.name),
                        ),
                    ),
                ),
                SiteDrawerSection(
                    library,
                    listOf(
                        gatedEntry(
                            str(R.string.redgifs_liked), R.drawable.ic_baseline_favorite_24,
                            RedGifsFeedRoute("liked", "", str(R.string.redgifs_liked)), rgLoggedIn, RedGifsLoginRoute,
                        ),
                        gatedEntry(
                            str(R.string.redgifs_following), R.drawable.ic_video_person_24,
                            RedGifsUsersRoute(RedGifsUsersMode.FOLLOWING.name), rgLoggedIn, RedGifsLoginRoute,
                        ),
                    ),
                ),
            )
        }

        SiteType.BUONDUA -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, BuonduaSearchRoute()),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, BuonduaHistoryRoute),
                ),
            ),
        )

        SiteType.BLINKGIRL -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, BlinkgirlSearchRoute()),
                    entry(str(R.string.blinkgirl_drawer_categories), R.drawable.ic_drawer_category, BlinkgirlBrowseRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, BlinkgirlHistoryRoute),
                ),
            ),
        )

        SiteType.HANIME, SiteType.JAVCHU -> emptyList()

        else -> com.yenaly.han1meviewer.sites.SiteRegistry.drawerSections(
            site,
            com.yenaly.han1meviewer.sites.SiteDrawerScope(
                context = context,
                loggedIn = loggedIn,
                home = home,
                checkIn = checkIn,
                browseTitle = browse,
                libraryTitle = library,
                accountTitle = account,
            ),
        )
    }
}

private fun thisSiteSection(context: Context, site: SiteType): SiteDrawerSection =
    SiteDrawerSection(
        context.getString(R.string.settings_drawer_this_site),
        listOf(
            entry(
                context.getString(R.string.hub_site_settings_title, siteSettingsLabel(site)),
                R.drawable.ic_settings_tune_24,
                HomeSettingsRoute,
            ),
        ),
    )

private fun appEntries(context: Context): List<SiteDrawerEntry> = listOf(
    entry(context.getString(R.string.download), R.drawable.ic_baseline_download_24, DownloadRoute),
    entry(context.getString(R.string.hub_image_downloads), R.drawable.ic_baseline_image_24, ImageDownloadsRoute),
    entry(context.getString(R.string.hub_gif_downloads), R.drawable.ic_baseline_image_24, GifDownloadsRoute),
    entry(context.getString(R.string.settings), R.drawable.ic_baseline_settings_24, HomeSettingsRoute),
    entry(context.getString(R.string.drawer_watch_history_all), R.drawable.ic_drawer_library, UnifiedHistoryRoute),
)

@Composable
fun SiteDrawerContent(
    site: SiteType,
    navigator: Navigator,
    onClose: () -> Unit,
    onSwitchSiteClick: () -> Unit,
    refreshKey: Any = Unit,
) {
    val context = LocalContext.current
    val status = androidx.compose.runtime.remember(site, refreshKey) { siteLoginStatus(context, site) }
    val siteSections = siteDrawerSections(context, site, status.loggedIn)
    val sections = siteSections +
            listOfNotNull(thisSiteSection(context, site).takeIf { siteSections.isNotEmpty() }) +
            SiteDrawerSection(
                context.getString(R.string.site_drawer_section_app),
                appEntries(context),
            )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SiteDrawerHeader(
            site = site,
            status = status,
            onStatusClick = status.onClick?.let { click ->
                {
                    onClose()
                    click(navigator)
                }
            },
            onSwitchSiteClick = onSwitchSiteClick,
        )
        sections.filter { it.entries.isNotEmpty() }.forEach { section ->
            DrawerSectionHeader(section.title)
            section.entries.forEach { entry ->
                DrawerItem(entry) {
                    onClose()
                    entry.onClick(navigator)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun DrawerSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.dp, end = 16.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
internal fun DrawerNavItem(
    title: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    locked: Boolean = false,
) {
    NavigationDrawerItem(
        label = {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        icon = {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        },
        badge = if (locked) {
            {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.login_first),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else null,
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 1.dp)
            .height(52.dp),
    )
}

@Composable
private fun DrawerItem(entry: SiteDrawerEntry, onClick: () -> Unit) {
    DrawerNavItem(
        title = entry.title,
        iconRes = entry.iconRes,
        selected = false,
        onClick = onClick,
        locked = entry.locked,
    )
}

@Composable
private fun SiteDrawerHeader(
    site: SiteType,
    status: SiteLoginStatus,
    onStatusClick: (() -> Unit)?,
    onSwitchSiteClick: () -> Unit,
) {
    DrawerHeaderCard(
        avatarModel = status.avatarUrl,
        loggedIn = status.loggedIn,
        signInAvailable = status.loggedIn || status.onClick != null,
        title = status.title,
        subtitle = status.subtitle,
        badge = CrossSiteNavigator.instance().siteLabel(site),
        onSwitchSiteClick = onSwitchSiteClick,
        onAvatarClick = onStatusClick,
        onTitleClick = onStatusClick,
    )
}
