package com.yenaly.han1meviewer.ui.screen.main

import com.yenaly.han1meviewer.ui.navigation.settings.siteSettingsLabel
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSavedRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvPlaylistsRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSiteHistoryRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvLoginRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.library.RouVideoLibraryTab
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoLibraryRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoAccountRoute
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
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetwork
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosBrowseRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosSearchRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionListRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionSearchRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpHistoryRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpListRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpModelsRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpSearchRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.browse.RedGifsUsersMode
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsFeedRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsLoginRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsImagesRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsNichesRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsSearchRoute
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.RedGifsUsersRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeEntityRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeListRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeListRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeSearchRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeSearchRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidEntityRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidListRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostHistoryRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostListRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostSearchRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruHistoryRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruIndexRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruListRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruSearchRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavHistoryRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavSearchRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoHistoryRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoSearchRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterAuth
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterAccountRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterChannelsRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterCreatorsRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterPhotosRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterCategoryRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterLibraryRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterStarsRoute
import com.yenaly.han1meviewer.SitesHub.XHamster.ui.navigation.XHamsterSearchRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderCookiesRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderLoginRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSearchRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirProfileCache
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryProfileCache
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
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsListRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsSearchRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleListRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsListRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleSearchRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsSearchRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerConstants
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerListRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerSearchRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryConstants
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryHistoryRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryListRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGallerySearchRoute
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserListRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserSearchRoute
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
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderSettingsRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaAccountRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaLibraryRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLibraryTab
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaPlaylistsRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaRecentEpisodesRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaSettingsHubRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaUpcomingRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvHistoryRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvSettingsHubRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirAnnouncementsRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryAnnouncementsRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirChatRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryChatRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberrySearchRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirPicturesRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryPicturesRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirSettingsRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberrySettingsRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirTagsIndexRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryTagsIndexRoute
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

        SiteType.SUPJAV -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, SupJavSearchRoute()),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, SupJavHistoryRoute)),
            ),
        )

        SiteType.FULLVIDEOS -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, FullVideosSearchRoute()),
                    entry(str(R.string.fullvideos_categories), R.drawable.baseline_grid_24, FullVideosBrowseRoute("categories")),
                    entry(str(R.string.fullvideos_models), R.drawable.baseline_grid_24, FullVideosBrowseRoute("models")),
                    entry(str(R.string.fullvideos_sites), R.drawable.baseline_grid_24, FullVideosBrowseRoute("sites")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, FullVideosHistoryRoute)),
            ),
        )

        SiteType.WUMAOBI -> {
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

        SiteType.FUCKINGSESSION -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, FuckingSessionSearchRoute()),
                    entry("HD Porn", R.drawable.baseline_grid_24, FuckingSessionListRoute("HD Porn", "/category/hd-porn")),
                    entry("Anal", R.drawable.baseline_grid_24, FuckingSessionListRoute("Anal", "/category/anal")),
                    entry("MILF", R.drawable.baseline_grid_24, FuckingSessionListRoute("MILF", "/category/milf")),
                    entry("Asian Uncensored", R.drawable.baseline_grid_24, FuckingSessionListRoute("Asian Uncensored", "/category/asian-uncensored")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, FuckingSessionHistoryRoute)),
            ),
        )

        SiteType.HORNYSIMP -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, HornySimpSearchRoute()),
                    entry("Latest Leaks", R.drawable.baseline_grid_24, HornySimpListRoute("Latest Leaks", "/leaked-clips")),
                    entry("HD Porn", R.drawable.baseline_grid_24, HornySimpListRoute("HD Porn", "/hd-porns")),
                    entry("JAV", R.drawable.baseline_grid_24, HornySimpListRoute("JAV", "/jav")),
                    entry("Trending", R.drawable.baseline_grid_24, HornySimpListRoute("Trending", "/trending")),
                    entry(str(R.string.hornysimp_models_title), R.drawable.baseline_grid_24, HornySimpModelsRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, HornySimpHistoryRoute)),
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

        SiteType.XXXTUBE -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, XXXTubeSearchRoute()),
                    entry(str(R.string.xxxtube_models), R.drawable.baseline_grid_24, XXXTubeEntityRoute("models")),
                    entry(str(R.string.xxxtube_categories), R.drawable.baseline_grid_24, XXXTubeEntityRoute("categories")),
                    entry("Top Rated", R.drawable.baseline_grid_24, XXXTubeListRoute("Top Rated", "/videos/?by=rating")),
                    entry("Most Viewed", R.drawable.baseline_grid_24, XXXTubeListRoute("Most Viewed", "/videos/?by=video_viewed")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, XXXTubeHistoryRoute)),
            ),
        )

        SiteType.COSPLAYPORNTUBE -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CosplayPornTubeSearchRoute()),
                    entry("Newest", R.drawable.baseline_grid_24, CosplayPornTubeListRoute("Newest", "/?orderby=date")),
                    entry("Most Popular", R.drawable.baseline_grid_24, CosplayPornTubeListRoute("Most Popular", "/?orderby=views")),
                ) + CosplayPornTubeConstants.CATEGORY_PAGES.map { page ->
                    entry(page.title, R.drawable.baseline_grid_24, CosplayPornTubeListRoute(page.title, page.path))
                },
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, CosplayPornTubeHistoryRoute)),
            ),
        )

        SiteType.THOTVID -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, ThotvidSearchRoute()),
                    entry(str(R.string.thotvid_models), R.drawable.baseline_grid_24, ThotvidEntityRoute("actors")),
                    entry(str(R.string.thotvid_categories), R.drawable.baseline_grid_24, ThotvidEntityRoute("categories")),
                    entry("Most Viewed", R.drawable.baseline_grid_24, ThotvidListRoute("Most Viewed", "/?filter=most-viewed")),
                    entry("Longest", R.drawable.baseline_grid_24, ThotvidListRoute("Longest", "/?filter=longest")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, ThotvidHistoryRoute)),
            ),
        )

        SiteType.JAVMOST -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, JavMostSearchRoute()),
                ) + JavMostConstants.SECTIONS.drop(1).map {
                    entry(it.title, R.drawable.baseline_grid_24, JavMostListRoute(it.title, it.type, it.group))
                },
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, JavMostHistoryRoute)),
            ),
        )

        SiteType.PERVERZIJA -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaSearchRoute()),
                ) + com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants.SECTIONS.drop(1).map {
                    entry(
                        it.title,
                        R.drawable.baseline_grid_24,
                        com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaListRoute(it.title, it.path),
                    )
                } + listOf(
                    entry(str(R.string.perverzija_studios), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaBrowseRoute("studios")),
                    entry(str(R.string.perverzija_stars), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaBrowseRoute("stars")),
                    entry(str(R.string.perverzija_tags), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaBrowseRoute("tags")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaHistoryRoute)),
            ),
        )

        SiteType.JAVDOCK -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockSearchRoute()),
                    entry(str(R.string.javdock_pornstars), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockEntityRoute("pornstars")),
                    entry(str(R.string.javdock_studios), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockEntityRoute("studios")),
                    entry(str(R.string.javdock_categories), R.drawable.baseline_grid_24, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockEntityRoute("categories")),
                ) + com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants.SECTIONS.map {
                    entry(
                        it.title,
                        R.drawable.baseline_grid_24,
                        com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockListRoute(it.title, it.path),
                    )
                },
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockHistoryRoute)),
            ),
        )

        SiteType.JAVGURU -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, JavGuruSearchRoute()),
                ) + JavGuruConstants.SECTIONS.drop(1).map {
                    entry(it.title, R.drawable.baseline_grid_24, JavGuruListRoute(it.title, "path", it.path))
                } + JavGuruConstants.INDEXES.map {
                    entry(it.title, R.drawable.baseline_grid_24, JavGuruIndexRoute(it.title, it.path, it.type))
                },
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, JavGuruHistoryRoute)),
            ),
        )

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

        SiteType.ROUVIDEO -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, RouVideoSearchRoute()),
                    entry(str(R.string.rouvideo_categories), R.drawable.ic_drawer_category, RouVideoCategoriesRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, RouVideoHistoryRoute),
                    gatedEntry(str(R.string.rouvideo_my_follows), R.drawable.ic_subscribtion, RouVideoLibraryRoute(RouVideoLibraryTab.FOLLOWS.name), loggedIn, RouVideoAccountRoute),
                    gatedEntry(str(R.string.rouvideo_my_favorites), R.drawable.ic_baseline_favorite_24, RouVideoLibraryRoute(RouVideoLibraryTab.FAVORITES.name), loggedIn, RouVideoAccountRoute),
                    gatedEntry(str(R.string.rouvideo_online_watch_history), history, RouVideoLibraryRoute(RouVideoLibraryTab.HISTORY.name), loggedIn, RouVideoAccountRoute),
                ),
            ),
        )

        SiteType.XHAMSTER -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, XHamsterSearchRoute()),
                    entry(str(R.string.xhamster_categories), R.drawable.ic_drawer_category, XHamsterCategoriesRoute),
                    entry(str(R.string.xhamster_channels), R.drawable.ic_drawer_channel, XHamsterChannelsRoute),
                    entry(str(R.string.xhamster_creators), R.drawable.ic_drawer_creator, XHamsterCreatorsRoute),
                    entry(str(R.string.xhamster_photos), R.drawable.ic_drawer_photos, XHamsterPhotosRoute),
                    entry(str(R.string.xhamster_stars), R.drawable.ic_drawer_creator, XHamsterStarsRoute),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, XHamsterHistoryRoute),
                    gatedEntry(str(R.string.xhamster_watch_history), history, XHamsterLibraryRoute("HISTORY"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_my_favorites), R.drawable.ic_baseline_favorite_24, XHamsterLibraryRoute("FAVORITES"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.watch_later), R.drawable.ic_baseline_watch_later_24, XHamsterLibraryRoute("WATCH_LATER"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_liked_videos), R.drawable.ic_baseline_thumb_up_alt_24, XHamsterLibraryRoute("LIKED"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_playlists), R.drawable.ic_drawer_category, XHamsterLibraryRoute("PLAYLISTS"), loggedIn, XHamsterAccountRoute),
                    gatedEntry(str(R.string.xhamster_my_subscriptions), R.drawable.ic_subscribtion, XHamsterLibraryRoute("SUBSCRIPTIONS"), loggedIn, XHamsterAccountRoute),
                ),
            ),
        )

        SiteType.COSPLAYTELE -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CosplayteleSearchRoute()),
                    entry(
                        str(R.string.cosplaytele_drawer_24h), history,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_24H.path, CosplayteleConstants.SECTION_24H.title),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_videos), R.drawable.ic_drawer_photos,
                        CosplayteleListRoute(CosplayteleConstants.HOME_SECTIONS[2].path, CosplayteleConstants.HOME_SECTIONS[2].title),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_top_search), R.drawable.ic_drawer_label,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_TOP_SEARCH.path, CosplayteleConstants.SECTION_TOP_SEARCH.title, true),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_best), R.drawable.ic_drawer_creator,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_BEST.path, CosplayteleConstants.SECTION_BEST.title, true),
                    ),
                    entry(
                        str(R.string.cosplaytele_drawer_explore), R.drawable.ic_drawer_category,
                        CosplayteleListRoute(CosplayteleConstants.SECTION_EXPLORE.path, CosplayteleConstants.SECTION_EXPLORE.title, true),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CosplayteleHistoryRoute),
                ),
            ),
        )

        SiteType.COSPLAYBOOBS -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CosplayboobsSearchRoute()),
                    entry(
                        str(R.string.cosplayboobs_drawer_top), history,
                        CosplayboobsListRoute(CosplayboobsConstants.SECTION_TOP.path, CosplayboobsConstants.SECTION_TOP.title),
                    ),
                    entry(
                        str(R.string.cosplayboobs_drawer_videos), R.drawable.ic_drawer_photos,
                        CosplayboobsListRoute(CosplayboobsConstants.SECTION_VIDEOS.path, CosplayboobsConstants.SECTION_VIDEOS.title),
                    ),
                    entry(
                        str(R.string.cosplayboobs_drawer_explore), R.drawable.ic_drawer_category,
                        CosplayboobsListRoute(CosplayboobsConstants.SECTION_EXPLORE.path, CosplayboobsConstants.SECTION_EXPLORE.title, true),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CosplayboobsHistoryRoute),
                ),
            ),
        )

        SiteType.STRAWBERRYFIELDS -> listOf(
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

        SiteType.COSER -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CoserSearchRoute()),
                    entry(
                        str(R.string.coser_drawer_trending), history,
                        CoserListRoute(CoserConstants.SECTION_TRENDING.path, CoserConstants.SECTION_TRENDING.title),
                    ),
                    entry(
                        str(R.string.coser_drawer_latest), R.drawable.ic_drawer_photos,
                        CoserListRoute(CoserConstants.SECTION_LATEST.path, CoserConstants.SECTION_LATEST.title),
                    ),
                    entry(
                        str(R.string.coser_drawer_most_viewed), R.drawable.ic_drawer_creator,
                        CoserListRoute(CoserConstants.SECTION_MOST_VIEWED.path, CoserConstants.SECTION_MOST_VIEWED.title),
                    ),
                    entry(
                        str(R.string.coser_drawer_series), R.drawable.ic_drawer_category,
                        CoserListRoute(CoserConstants.SECTION_SERIES.path, CoserConstants.SECTION_SERIES.title, true),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CoserHistoryRoute),
                ),
            ),
        )

        SiteType.COOMER -> listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, CoomerSearchRoute()),
                    entry(
                        str(R.string.coomer_drawer_creators), R.drawable.ic_drawer_creator,
                        CoomerListRoute(CoomerConstants.SECTION_CREATORS.path, CoomerConstants.SECTION_CREATORS.title),
                    ),
                    entry(
                        str(R.string.coomer_drawer_favorited), R.drawable.ic_drawer_category,
                        CoomerListRoute(CoomerConstants.SECTION_FAVORITED.path, CoomerConstants.SECTION_FAVORITED.title),
                    ),
                    entry(
                        str(R.string.coomer_drawer_posts), R.drawable.ic_drawer_photos,
                        CoomerListRoute(CoomerConstants.SECTION_POSTS.path, CoomerConstants.SECTION_POSTS.title),
                    ),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(
                    entry(str(R.string.watch_history), history, CoomerHistoryRoute),
                ),
            ),
        )

        SiteType.LEAKGALLERY -> listOf(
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

        SiteType.HANIME, SiteType.JAVCHU -> emptyList()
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
