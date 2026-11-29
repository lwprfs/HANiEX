package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsCard
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

const val STRAWBERRYFIELDS_CARD_RATIO = 3f / 4f
private const val VIDEO_CARD_RATIO = 16f / 9f

fun strawberryFieldsCardRatio(card: StrawberryFieldsCard): Float =
    if (card.slug.startsWith(StrawberryFieldsConstants.PREFIX_VIDEO)) VIDEO_CARD_RATIO
    else STRAWBERRYFIELDS_CARD_RATIO

@Composable
fun strawberryFieldsBadges(card: StrawberryFieldsCard): Pair<String?, String?> {
    val photos = if (card.photoCount > 0) stringResource(R.string.strawberryfields_badge_photos, card.photoCount) else null
    val video = card.videoLength.ifBlank {
        if (card.slug.startsWith(StrawberryFieldsConstants.PREFIX_VIDEO)) {
            stringResource(R.string.strawberryfields_badge_video)
        } else ""
    }.ifBlank { null }
    return photos to video
}

@Composable
fun StrawberryFieldsCardGrid(
    state: StrawberryFieldsListUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPost: (String) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    emptyHint: String = stringResource(R.string.strawberryfields_nothing_here),
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val imageLoader = StrawberryFieldsImageLoader.get(LocalContext.current)
    if (state.cards.isEmpty()) {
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
        items(state.cards, key = { it.slug }) { card ->
            val (photos, video) = strawberryFieldsBadges(card)
            SiteVideoCard(
                title = card.title,
                coverUrl = card.coverUrl,
                onClick = { onOpenPost(card.slug) },
                aspectRatio = strawberryFieldsCardRatio(card),
                views = card.views.ifBlank { null },
                subtitle = card.studio.ifBlank { null },
                topEndBadge = photos,
                bottomStartBadge = video,
                imageLoader = imageLoader,
                contentScale = ContentScale.Crop,
                imageCard = true,
                playlistCode = card.slug,
                playlistSite = com.yenaly.han1meviewer.SiteType.STRAWBERRYFIELDS,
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
