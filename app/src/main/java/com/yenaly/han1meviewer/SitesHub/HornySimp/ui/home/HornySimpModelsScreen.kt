package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home

import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.component.rememberTermPins
import com.yenaly.han1meviewer.ui.component.PinnedBadge
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpImageLoader
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelCard
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun HornySimpModelsScreen(
    onBack: () -> Unit,
    onNavigateToModel: (name: String, slug: String) -> Unit,
    viewModel: HornySimpModelsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var letter by rememberSaveable { mutableStateOf("") }
    var input by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    val allLabel = stringResource(R.string.hornysimp_models_all)
    val pins = rememberTermPins("HornySimp:models")
    val orderedModels = remember(pins, state.items) { pins.order(state.items) { it.slug } }

    LaunchedEffect(letter, query) { viewModel.setFilter(letter, query) }

    LaunchedEffect(input) {
        val q = input.trim()
        if (q == query) return@LaunchedEffect
        delay(400)
        letter = ""
        query = q
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.hornysimp_models_title)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        val gridState = rememberLazyGridState()
        val nearEnd by remember(gridState) {
            derivedStateOf {
                val info = gridState.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                info.totalItemsCount > 0 && last >= info.totalItemsCount - 6
            }
        }
        LaunchedEffect(gridState, state.items.size) {
            snapshotFlow { nearEnd }.distinctUntilChanged().filter { it }.collect { viewModel.loadMore() }
        }
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                state = rememberSyncedTextFieldState(input, { input = it }),
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp),
                placeholder = { Text(stringResource(R.string.hornysimp_models_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = { input = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = {
                    letter = ""
                    query = input.trim()
                },
            )
            SiteChipRow(
                options = HornySimpConstants.MODEL_LETTERS,
                selected = letter,
                label = { if (it.isEmpty()) allLabel else it },
                onSelect = {
                    letter = it
                    input = ""
                    query = ""
                },
                key = { it },
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SitePullToRefresh(
                    loading = state.isLoading,
                    onRefresh = { viewModel.refresh() },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(104.dp),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when {
                            state.items.isEmpty() && state.isLoading -> item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(top = 48.dp)) { SiteLoadingContent() }
                            }

                            state.items.isEmpty() && state.error != null -> item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(top = 48.dp)) {
                                    SiteErrorContent(message = state.error ?: "", onRetry = { viewModel.refresh() })
                                }
                            }

                            state.items.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(top = 48.dp)) {
                                    SiteEmptyContent(hint = stringResource(R.string.hornysimp_nothing_here))
                                }
                            }

                            else -> items(orderedModels, key = { it.slug }) { model ->
                                HornySimpModelTile(
                                    model = model,
                                    onClick = { onNavigateToModel(model.name, model.slug) },
                                    onLongClick = { pins.toggle(model.slug) },
                                    isPinned = pins.isPinned(model.slug),
                                )
                            }
                        }
                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }
                }
                SiteScrollToTopButton(gridState)
            }
        }
    }
}

@Composable
private fun HornySimpModelTile(
    model: HornySimpModelCard,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isPinned: Boolean,
) {
    val context = LocalContext.current
    val imageLoader = remember { HornySimpImageLoader.get(context) }
    val fallback = rememberVectorPainter(Icons.Default.Person)
    val rawCount = model.videoCount.trim()
    val countText = rawCount.toIntOrNull()
        ?.let { stringResource(R.string.hornysimp_video_count, it) }
        ?: rawCount
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (model.avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = model.avatarUrl,
                    imageLoader = imageLoader,
                    contentDescription = model.name,
                    contentScale = ContentScale.Crop,
                    placeholder = fallback,
                    error = fallback,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = fallback,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp),
                )
            }
            if (isPinned) {
                PinnedBadge(Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
        Text(
            text = model.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (countText.isNotBlank()) {
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
