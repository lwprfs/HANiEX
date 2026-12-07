package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsSession
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsGif
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsFeedOptions
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsFeedSource
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsRepo
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.shorts.RedGifsImageViewer
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.shorts.RedGifsShortsPlayer
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.shorts.toSiteShort
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.content.LoginLockedContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsGrid
import kotlinx.coroutines.launch

@Composable
fun RedGifsFeedContent(
    source: RedGifsFeedSource,
    modifier: Modifier = Modifier,
    onLogin: () -> Unit = {},
    images: Boolean = false,
    order: String? = null,
    forYouSource: String = "all",
    tags: List<String> = emptyList(),
) {
    val context = LocalContext.current
    val imageLoader = remember { RedGifsImageLoader.get(context) }
    val scope = rememberCoroutineScope()
    val epoch by RedGifsSession.instance().epoch.collectAsStateWithLifecycle()
    val loggedIn = remember(epoch) { RedGifsAuth.instance().isLoggedIn }
    val blocked = source.requiresLogin && !loggedIn

    var gifs by remember { mutableStateOf<List<RedGifsGif>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var hasNext by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf<Int?>(null) }
    val options = remember(images, order, forYouSource, tags) { RedGifsFeedOptions(order, images, forYouSource, tags) }
    fun RedGifsGif.postKey(): String = galleryId ?: id

    LaunchedEffect(source, reload, epoch, options) {
        if (blocked) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        RedGifsRepo.instance().feed(source, 1, options)
            .onSuccess { result ->
                gifs = result.gifs.distinctBy { it.postKey() }
                page = result.page
                hasNext = result.hasNext && result.gifs.isNotEmpty()
            }
            .onFailure {
                gifs = emptyList()
                hasNext = false
                error = it.message ?: it.javaClass.simpleName
            }
        loading = false
    }

    fun loadMore() {
        if (!hasNext || loadingMore || loading) return
        loadingMore = true
        scope.launch {
            RedGifsRepo.instance().feed(source, page + 1, options)
                .onSuccess { result ->
                    val known = gifs.map { it.postKey() }.toHashSet()
                    val fresh = result.gifs.filter { it.postKey() !in known }.distinctBy { it.postKey() }
                    gifs = gifs + fresh
                    page = maxOf(page + 1, result.page)
                    hasNext = result.hasNext && fresh.isNotEmpty()
                }
                .onFailure { hasNext = false }
            loadingMore = false
        }
    }

    val shorts = remember(gifs) { gifs.map { it.toSiteShort() } }

    Box(modifier.fillMaxSize()) {
        when {
            blocked -> LoginLockedContent(onSignIn = onLogin)
            loading && gifs.isEmpty() -> SiteLoadingContent()
            gifs.isEmpty() && error != null -> SiteErrorContent(message = error, onRetry = { reload++ })
            gifs.isEmpty() -> SiteEmptyContent(hint = stringResource(R.string.redgifs_empty))
            else -> SiteShortsGrid(
                site = com.yenaly.han1meviewer.SiteType.REDGIFS,
                items = shorts,
                onOpen = { playing = it },
                imageLoader = imageLoader,
                hasMore = hasNext,
                loadingMore = loadingMore,
                onLoadMore = { loadMore() },
            )
        }
    }

    playing?.let { start ->
        if (images) {
            RedGifsImageViewer(
                posts = gifs,
                initialIndex = start,
                hasMore = hasNext,
                onLoadMore = { loadMore() },
                onDismiss = { playing = null },
            )
        } else {
            RedGifsShortsPlayer(
                items = shorts,
                initialIndex = start,
                hasMore = hasNext,
                onLoadMore = { loadMore() },
                onDismiss = { playing = null },
            )
        }
    }
}
