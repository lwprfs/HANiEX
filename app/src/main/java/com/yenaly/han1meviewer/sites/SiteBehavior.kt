package com.yenaly.han1meviewer.sites

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import coil3.ImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerEntry
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection
import kotlinx.coroutines.flow.Flow
import okhttp3.HttpUrl
import okhttp3.OkHttpClient

/**
 * Everything a site does (as opposed to what it is, see [SiteDescriptor]): navigation, drawer,
 * deep links, network, image loading, settings, history and downloads.
 *
 * Every member is optional. A site only fills what it has, and the shared code falls back to a
 * safe default (no route, no drawer sections, `ServiceCreator.downloadClient`, ...) for the rest.
 * Hard-coded sites keep their `when (siteType)` branches and ignore this class.
 */
data class SiteBehavior(
    // ---- Navigation -------------------------------------------------------------------------
    val homeRoute: NavKey? = null,
    val videoRoute: ((videoCode: String, resumePosition: Long) -> NavKey)? = null,
    /**
     * Video route for sites whose page needs a path or an auto-play flag (MissAV, HentaiMama,
     * FapFolder). When set it wins over [videoRoute]; [path] is `null` when the caller has none.
     */
    val videoRouteFull: ((videoCode: String, path: String?, resumePosition: Long, autoPlay: Boolean) -> NavKey)? = null,
    val searchRoute: ((query: String?) -> NavKey)? = null,
    val navHost: (@Composable (SiteNavHostParams) -> Unit)? = null,
    val drawerSections: ((SiteDrawerScope) -> List<SiteDrawerSection>)? = null,
    val deepLink: ((SiteDeepLinkRequest) -> SiteDeepLinkTarget?)? = null,
    // ---- Network ----------------------------------------------------------------------------
    val rebuildNetwork: (() -> Unit)? = null,
    val imageLoader: ((Context) -> ImageLoader)? = null,
    // ---- Settings ---------------------------------------------------------------------------
    val settings: SiteSettingsBehavior? = null,
    // ---- Data -------------------------------------------------------------------------------
    val history: SiteHistoryStore? = null,
    val downloads: SiteDownloadBehavior? = null,
)

/** What the shared main nav host hands to a site's own nav host. */
class SiteNavHostParams(
    val activity: MainActivity,
    val navigator: Navigator,
    val navigationState: NavigationState,
    val onDestinationChanged: (MainDestinationSpec) -> Unit,
)

/** The helpers `siteDrawerSections` builds for every site, so a site only lists its entries. */
class SiteDrawerScope(
    val context: Context,
    val loggedIn: Boolean,
    val home: SiteDrawerEntry,
    val checkIn: SiteDrawerEntry,
    val browseTitle: String,
    val libraryTitle: String,
    val accountTitle: String,
) {
    val historyIcon: Int = R.drawable.ic_baseline_history_24

    fun str(@StringRes res: Int): String = context.getString(res)

    fun entry(title: String, icon: Int, route: NavKey): SiteDrawerEntry =
        SiteDrawerEntry(title, icon) { nav -> nav.navigateSafely(route) }

    /** Entry that shows a lock and opens [loginRoute] instead of [route] while [signedIn] is false. */
    fun gatedEntry(
        title: String,
        icon: Int,
        route: NavKey,
        signedIn: Boolean,
        loginRoute: NavKey,
    ): SiteDrawerEntry = SiteDrawerEntry(title, icon, locked = !signedIn) { nav ->
        nav.navigateSafely(if (signedIn) route else loginRoute)
    }
}

/** A link on the site's own host, already split the way `SiteDeepLink` splits it. */
class SiteDeepLinkRequest(
    val url: HttpUrl,
    val segments: List<String>,
    val encodedPath: String,
) {
    /** Non-blank value of query parameter [name], or `null`. */
    fun keyword(name: String): String? =
        url.queryParameter(name)?.trim()?.takeIf { it.isNotEmpty() }
}

sealed interface SiteDeepLinkTarget {
    data class Video(val code: String, val path: String? = null) : SiteDeepLinkTarget
    data class Search(val query: String) : SiteDeepLinkTarget
}

/** Settings entries for the site: the "playback" row, "reset to defaults" and search keywords. */
data class SiteSettingsBehavior(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    /** Opens the site's own settings screen. */
    val route: NavKey,
    val resetDefaults: (() -> Unit)? = null,
    /** String resources the in-app settings search should match for this site. */
    val searchEntryRes: IntArray = intArrayOf(),
)

/** One watched item, in the shape the unified history, check-in picker and backup all need. */
data class SiteHistoryRow(
    val videoCode: String,
    val title: String,
    val coverUrl: String,
    val watchDate: Long,
    val lastPosition: Long,
    val totalDuration: Long,
)

/**
 * The site's watch history, behind one interface so the unified history screen, the local watch
 * recorder, the check-in picker and backup no longer need a typed database per site.
 */
interface SiteHistoryStore {
    fun observe(): Flow<List<SiteHistoryRow>>

    /** Most recent items first. */
    suspend fun recent(limit: Int): List<SiteHistoryRow>

    suspend fun delete(videoCode: String)

    suspend fun deleteAll()

    suspend fun saveProgress(
        videoCode: String,
        title: String,
        coverUrl: String,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
        completed: Boolean,
    )

    /** Whole history as one JSON string for backup; the format is private to the site. */
    suspend fun exportJson(): String

    /** Replaces the history with what [exportJson] produced. */
    suspend fun importJson(json: String)
}

class SiteStream(
    val url: String,
    val quality: String,
    val title: String,
    val coverUrl: String?,
)

/** What the download/playlist code needs to fetch the site's streams. */
data class SiteDownloadBehavior(
    /** Client for stream requests; `null` means the shared download client. */
    val client: (() -> OkHttpClient)? = null,
    /** Extra request headers for a stream of [rawCode] (the site's own code, no prefix). */
    val headers: ((rawCode: String) -> Map<String, String>)? = null,
    /** Picks the stream the playlist downloader should fetch; `null` means there is none. */
    val resolveStream: (suspend (rawCode: String) -> SiteStream?)? = null,
)
