package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list

import com.yenaly.han1meviewer.ui.component.rememberTermPins
import com.yenaly.han1meviewer.ui.component.PinnedBadge
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsCard
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTerm
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

const val COSPLAYBOOBS_CARD_RATIO = 3f / 4f
const val COSPLAYBOOBS_VIDEO_CARD_RATIO = 3f / 2f

@Composable
fun cosplayboobsBadges(card: CosplayboobsCard): Pair<String?, String?> {
    val photos = if (card.photoCount > 0) stringResource(R.string.cosplayboobs_badge_photos, card.photoCount) else null
    val video = when {
        card.videoCount <= 0 -> null
        card.duration.isNotBlank() -> card.duration
        else -> stringResource(R.string.cosplayboobs_badge_video)
    }
    return photos to video
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CosplayboobsCardGrid(
    state: CosplayboobsListUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenTerm: (CosplayboobsTerm) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    emptyHint: String = stringResource(R.string.cosplayboobs_nothing_here),
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val imageLoader = CosplayboobsImageLoader.get(LocalContext.current)
    if (state.cards.isEmpty() && state.terms.isEmpty()) {
        Column(modifier = modifier.fillMaxSize()) {
            if (header != null) Box(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) { header() }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> SiteLoadingContent()
                    state.error != null -> SiteErrorContent(message = state.error, onRetry = onRetry)
                    else -> SiteEmptyContent(hint = emptyHint)
                }
            }
        }
        return
    }

    val nearEnd by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 6
        }
    }
    LaunchedEffect(gridState, state.cards.size) {
        snapshotFlow { nearEnd }.distinctUntilChanged().filter { it }.collect { onLoadMore() }
    }
    val pins = rememberTermPins("Cosplayboobs:terms")
    val orderedTerms = remember(pins, state.terms) { pins.order(state.terms) { "${it.kind.name}_${it.slug}" } }
    val columns = rememberVideoGridColumns().coerceAtLeast(2)
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (header != null) item(span = { GridItemSpan(maxLineSpan) }) { header() }
        items(orderedTerms, key = { "term_${it.kind.name}_${it.slug}" }) { term ->
            CosplayboobsTermCard(
                term = term,
                onClick = { onOpenTerm(term) },
                onLongClick = { pins.toggle("${term.kind.name}_${term.slug}") },
                isPinned = pins.isPinned("${term.kind.name}_${term.slug}"),
                imageLoader = imageLoader,
            )
        }
        items(state.cards, key = { it.slug }) { card ->
            val (photos, video) = cosplayboobsBadges(card)
            SiteVideoCard(
                title = card.title,
                coverUrl = card.coverUrl,
                onClick = { onOpenPost(card.slug) },
                aspectRatio = if (card.isVideo) COSPLAYBOOBS_VIDEO_CARD_RATIO else COSPLAYBOOBS_CARD_RATIO,
                topEndBadge = photos,
                bottomStartBadge = video,
                imageLoader = imageLoader,
                contentScale = ContentScale.Crop,
                playlistCode = card.slug,
                playlistSite = com.yenaly.han1meviewer.SiteType.COSPLAYBOOBS,
            )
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

@Composable
fun CosplayboobsTermCard(
    term: CosplayboobsTerm,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    isPinned: Boolean = false,
    imageLoader: coil3.ImageLoader,
    modifier: Modifier = Modifier,
) {
    val badge = if (term.count > 0) stringResource(R.string.cosplayboobs_badge_posts, term.count) else null
    if (term.thumbUrl.isNotBlank()) {
        SiteVideoCard(
            title = term.name,
            coverUrl = term.thumbUrl,
            onClick = onClick,
            onLongClick = onLongClick,
            isPinned = isPinned,
            modifier = modifier,
            aspectRatio = COSPLAYBOOBS_CARD_RATIO,
            topEndBadge = badge,
            imageLoader = imageLoader,
            contentScale = ContentScale.Crop,
        )
        return
    }
    Surface(
        modifier = modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(COSPLAYBOOBS_CARD_RATIO)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = term.name.trim().take(1).uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                if (isPinned) {
                    PinnedBadge(Modifier.align(Alignment.BottomEnd).padding(6.dp))
                }
                if (badge != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                    ) {
                        Text(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White,
                        )
                    }
                }
            }
            Text(
                text = term.name,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
