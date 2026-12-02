package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountEpisode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLibraryTab
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.SeriesCard
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAuth
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.login.rememberHentaiMamaLoginLauncher
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

/**
 * The signed-in user's library on HentaiMama: favorited series / episodes, playlists and
 * cloud watch history, all backed by the site's account endpoints.
 */
@Composable
fun HentaiMamaLibraryScreen(
    initialTab: HentaiMamaLibraryTab,
    onBack: () -> Unit,
    onOpenSeries: (slug: String) -> Unit,
    onOpenEpisode: (slug: String, url: String) -> Unit,
    onOpenPlaylist: (playlistId: String) -> Unit,
    viewModel: HentaiMamaLibraryViewModel = viewModel(),
) {
    val auth by HentaiMamaAuth.state.collectAsStateWithLifecycle()
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val launchLogin = rememberHentaiMamaLoginLauncher {
        if (it) viewModel.loadAccount(force = true)
    }
    var tab by remember { mutableStateOf(initialTab) }
    var confirmClear by remember { mutableStateOf(false) }
    val tabs = HentaiMamaLibraryTab.entries

    LaunchedEffect(tab, auth.loggedIn) {
        if (auth.loggedIn) viewModel.ensureLoaded(tab)
    }
    LaunchedEffect(ui.sort) {
        if (auth.loggedIn && (tab == HentaiMamaLibraryTab.SERIES || tab == HentaiMamaLibraryTab.EPISODES)) {
            viewModel.ensureLoaded(tab)
        }
    }
    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.hm_acc_library_title)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
                actions = {
                    if (auth.loggedIn) {
                        IconButton(onClick = { viewModel.refresh(tab) }) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.retry))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!auth.loggedIn) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    HentaiMamaSignInPrompt(onOpen = { launchLogin(it) })
                }
                return@Column
            }
            PrimaryScrollableTabRow(selectedTabIndex = tabs.indexOf(tab), edgePadding = 8.dp) {
                tabs.forEach { t ->
                    Tab(
                        selected = t == tab,
                        onClick = { tab = t },
                        text = { Text(stringResource(tabTitle(t))) },
                    )
                }
            }
            when (tab) {
                HentaiMamaLibraryTab.SERIES -> {
                    SortRow(ui.sort, viewModel::setSort)
                    PagedList(
                        state = ui.series,
                        emptyHint = stringResource(R.string.hm_acc_empty_series),
                        onRetry = { viewModel.refresh(tab) },
                        onLoadMore = { viewModel.loadMore(tab) },
                        keyOf = { it.slug },
                    ) { card ->
                        SeriesRow(
                            card = card,
                            onClick = { onOpenSeries(card.slug) },
                            onUnfavorite = { viewModel.unfavorite(card) },
                        )
                    }
                }

                HentaiMamaLibraryTab.EPISODES -> {
                    SortRow(ui.sort, viewModel::setSort)
                    PagedList(
                        state = ui.episodes,
                        emptyHint = stringResource(R.string.hm_acc_empty_episodes),
                        onRetry = { viewModel.refresh(tab) },
                        onLoadMore = { viewModel.loadMore(tab) },
                        keyOf = { it.url },
                    ) { ep ->
                        EpisodeRow(ep) { onOpenEpisode(ep.slug, ep.url) }
                    }
                }

                HentaiMamaLibraryTab.HISTORY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { viewModel.setHistoryPaused(!ui.historyPaused) }) {
                            Icon(
                                if (ui.historyPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null,
                            )
                            Text(
                                text = stringResource(
                                    if (ui.historyPaused) R.string.hm_acc_history_resume
                                    else R.string.hm_acc_history_pause,
                                ),
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                        TextButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null)
                            Text(
                                text = stringResource(R.string.hm_acc_history_clear),
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                    PagedList(
                        state = ui.history,
                        emptyHint = stringResource(R.string.hm_acc_empty_history),
                        onRetry = { viewModel.refresh(tab) },
                        onLoadMore = { viewModel.loadMore(tab) },
                        keyOf = { it.url },
                    ) { ep ->
                        EpisodeRow(ep) { onOpenEpisode(ep.slug, ep.url) }
                    }
                }

                HentaiMamaLibraryTab.PLAYLISTS -> {
                    val playlists = ui.account?.playlists
                    when {
                        playlists == null -> SiteLoadingContent()
                        playlists.isEmpty() -> SiteEmptyContent(
                            hint = stringResource(R.string.hm_acc_empty_playlists),
                        )
                        else -> LazyColumn(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(playlists, key = { it.id }) { pl ->
                                SimpleRow(
                                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                                    title = pl.title,
                                    onClick = { onOpenPlaylist(pl.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.hm_acc_history_clear)) },
            text = { Text(stringResource(R.string.hm_acc_history_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearHistory { }
                }) { Text(stringResource(R.string.hm_acc_history_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun tabTitle(tab: HentaiMamaLibraryTab): Int = when (tab) {
    HentaiMamaLibraryTab.SERIES -> R.string.hm_acc_tab_series
    HentaiMamaLibraryTab.EPISODES -> R.string.hm_acc_tab_episodes
    HentaiMamaLibraryTab.PLAYLISTS -> R.string.hm_acc_tab_playlists
    HentaiMamaLibraryTab.HISTORY -> R.string.hm_acc_tab_history
}

@Composable
private fun SortRow(current: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            SORT_RECENT to R.string.hm_acc_sort_recent,
            SORT_AZ to R.string.hm_acc_sort_az,
            SORT_VIEWS to R.string.hm_acc_sort_views,
        ).forEach { (key, label) ->
            FilterChip(
                selected = current == key,
                onClick = { onSelect(key) },
                label = { Text(stringResource(label)) },
            )
        }
    }
}

@Composable
private fun <T> PagedList(
    state: HentaiMamaListState<T>,
    emptyHint: String,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    keyOf: (T) -> Any,
    row: @Composable (T) -> Unit,
) {
    val listState: LazyListState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, state.items.size, state.hasNext) {
        if (nearEnd && state.hasNext) onLoadMore()
    }
    when {
        state.items.isEmpty() && (state.loading || !state.loaded) -> SiteLoadingContent()
        state.items.isEmpty() && state.error != null ->
            SiteErrorContent(message = state.error, onRetry = onRetry)
        state.items.isEmpty() -> SiteEmptyContent(hint = emptyHint)
        else -> LazyColumn(
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.items, key = keyOf) { row(it) }
            if (state.loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Poster(url: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val imageLoader = remember(context) { HentaiMamaImageLoader.get(context) }
    AsyncImage(
        model = url,
        contentDescription = null,
        imageLoader = imageLoader,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
private fun SeriesRow(card: SeriesCard, onClick: () -> Unit, onUnfavorite: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Poster(
                url = card.thumbFull.ifBlank { card.thumbSmall.orEmpty() }.ifBlank { null },
                modifier = Modifier.size(width = 64.dp, height = 92.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = listOfNotNull(
                    card.year?.toString(),
                    card.episodeCount?.takeIf { it > 0 }?.let { "$it EP" },
                    card.rating?.let { "★ $it" },
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (card.genres.isNotEmpty()) {
                    Text(
                        text = card.genres.take(4).joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (card.postId != null && !card.nonce.isNullOrBlank()) {
                IconButton(onClick = onUnfavorite) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = stringResource(R.string.hm_acc_remove_favorite),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(ep: HentaiMamaAccountEpisode, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Poster(url = ep.thumb, modifier = Modifier.size(width = 120.dp, height = 68.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = ep.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ep.subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
