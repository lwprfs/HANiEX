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

data class SiteBehavior(
    val homeRoute: NavKey? = null,
    val videoRoute: ((videoCode: String, resumePosition: Long) -> NavKey)? = null,
    val videoRouteFull: ((videoCode: String, path: String?, resumePosition: Long, autoPlay: Boolean) -> NavKey)? = null,
    val searchRoute: ((query: String?) -> NavKey)? = null,
    val navHost: (@Composable (SiteNavHostParams) -> Unit)? = null,
    val drawerSections: ((SiteDrawerScope) -> List<SiteDrawerSection>)? = null,
    val deepLink: ((SiteDeepLinkRequest) -> SiteDeepLinkTarget?)? = null,
    val rebuildNetwork: (() -> Unit)? = null,
    val imageLoader: ((Context) -> ImageLoader)? = null,
    val settings: SiteSettingsBehavior? = null,
    val history: SiteHistoryStore? = null,
    val downloads: SiteDownloadBehavior? = null,
)

class SiteNavHostParams(
    val activity: MainActivity,
    val navigator: Navigator,
    val navigationState: NavigationState,
    val onDestinationChanged: (MainDestinationSpec) -> Unit,
)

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

class SiteDeepLinkRequest(
    val url: HttpUrl,
    val segments: List<String>,
    val encodedPath: String,
) {
    fun keyword(name: String): String? =
        url.queryParameter(name)?.trim()?.takeIf { it.isNotEmpty() }
}

sealed interface SiteDeepLinkTarget {
    data class Video(val code: String, val path: String? = null) : SiteDeepLinkTarget
    data class Search(val query: String) : SiteDeepLinkTarget
}

data class SiteSettingsBehavior(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val route: NavKey,
    val resetDefaults: (() -> Unit)? = null,
    val searchEntryRes: IntArray = intArrayOf(),
)

data class SiteHistoryRow(
    val videoCode: String,
    val title: String,
    val coverUrl: String,
    val watchDate: Long,
    val lastPosition: Long,
    val totalDuration: Long,
)

interface SiteHistoryStore {
    fun observe(): Flow<List<SiteHistoryRow>>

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

    suspend fun exportJson(): String

    suspend fun importJson(json: String)
}

class SiteStream(
    val url: String,
    val quality: String,
    val title: String,
    val coverUrl: String?,
)

data class SiteDownloadBehavior(
    val client: (() -> OkHttpClient)? = null,
    val headers: ((rawCode: String) -> Map<String, String>)? = null,
    val resolveStream: (suspend (rawCode: String) -> SiteStream?)? = null,
)
