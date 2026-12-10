package com.yenaly.han1meviewer.SitesHub.PornOne.ui.shorts

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneImageLoader
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneShort
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneNetwork
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneRepo
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.shorts.SiteShort
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortMeta
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortOwner
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsPlayer
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsSource
import com.yenaly.han1meviewer.util.SiteImageSaver
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private class PornOneShortsSource(
    private val shortsById: () -> Map<String, PornOneShort>,
) : SiteShortsSource {

    override val site: SiteType = SiteType.PORNONE

    override val streamClient: OkHttpClient
        get() = PornOneNetwork.get().sharedOkHttpClient

    override fun imageLoader(context: Context): ImageLoader = PornOneImageLoader.get(context)

    override suspend fun loadMetas(shorts: List<SiteShort>): Result<Map<String, SiteShortMeta>> =
        runCatching {
            val known = shortsById()
            shorts.mapNotNull { short ->
                val item = known[short.id] ?: return@mapNotNull null
                val owner = item.user.takeIf { it.isNotBlank() }
                    ?.let { SiteShortOwner(name = it, avatarUrl = item.avatarUrl.ifBlank { null }) }
                short.id to SiteShortMeta(owner = owner)
            }.toMap()
        }

    override val supportsDownload: Boolean = true

    override suspend fun downloadShort(context: Context, short: SiteShort, creator: String?): Result<Unit> =
        SiteImageSaver.instance().saveGif(
            context = context,
            site = SiteType.PORNONE,
            url = short.videoUrl,
            creator = creator ?: shortsById()[short.id]?.user,
            baseName = short.id,
            title = short.title,
            coverUrl = short.coverUrl,
            pageUrl = short.pageUrl.ifBlank { null },
            views = short.views,
            durationSeconds = short.durationSeconds,
            client = PornOneNetwork.get().sharedOkHttpClient,
            headers = mapOf("Referer" to "${PornOneConstants.BASE_URL}/"),
        )
}

/**
 * Shorts feed. The paging endpoint (/ajax/shorts.php) is unknown, so more items come from
 * loading /shorts/ again and keeping the ones not seen yet.
 */
@Composable
fun PornOneShortsScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var shorts by remember { mutableStateOf<List<PornOneShort>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val source = remember { PornOneShortsSource { shorts.associateBy { it.id } } }

    LaunchedEffect(reload) {
        loading = true
        error = null
        PornOneRepo.instance().shorts()
            .onSuccess {
                shorts = it
                hasMore = it.isNotEmpty()
            }
            .onFailure { error = it.message ?: it.javaClass.simpleName }
        loading = false
    }

    fun loadMore() {
        if (!hasMore || loadingMore || loading) return
        loadingMore = true
        scope.launch {
            PornOneRepo.instance().shorts()
                .onSuccess { page ->
                    val known = shorts.map { it.id }.toHashSet()
                    val fresh = page.filter { it.id !in known }
                    shorts = shorts + fresh
                    hasMore = fresh.isNotEmpty()
                }
                .onFailure { hasMore = false }
            loadingMore = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        when {
            loading && shorts.isEmpty() -> SiteLoadingContent()
            shorts.isEmpty() && error != null ->
                SiteErrorContent(message = error.orEmpty(), onRetry = { reload++ })
            shorts.isEmpty() ->
                SiteEmptyContent(hint = stringResource(R.string.pornone_nothing_here))
            else -> {
                val items = remember(shorts) {
                    shorts.map {
                        SiteShort(
                            id = it.id,
                            title = it.title,
                            pageUrl = it.pageUrl,
                            videoUrl = it.videoUrl,
                            coverUrl = it.coverUrl,
                            durationSeconds = it.durationSeconds.takeIf { d -> d > 0 },
                        )
                    }
                }
                SiteShortsPlayer(
                    source = source,
                    items = items,
                    initialIndex = 0,
                    onDismiss = onBack,
                    hasMore = hasMore,
                    onLoadMore = { loadMore() },
                )
            }
        }
    }
}
