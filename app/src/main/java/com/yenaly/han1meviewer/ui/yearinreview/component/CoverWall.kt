package com.yenaly.han1meviewer.ui.yearinreview.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.ui.yearinreview.model.CoverRef

val LocalCoverLoadFailed = compositionLocalOf<((String) -> Unit)?> { null }

@Composable
private fun CoverTile(
    cover: CoverRef,
    modifier: Modifier = Modifier,
    showTitle: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val onCoverFailed = LocalCoverLoadFailed.current
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box {
            val placeholder = painterResource(R.drawable.h_chan_loading)
            val error = painterResource(R.drawable.h_chan_load_failed)
            if (cover.coverUrl.isBlank()) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            } else {
                RetryableImage(
                    model = cover.coverUrl,
                    contentDescription = cover.title,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    placeholder = placeholder,
                    error = error,
                    contentScale = ContentScale.Crop,
                    onLoadFailed = onCoverFailed?.let { report -> { report(cover.videoCode) } },
                )
            }
            if (showTitle) {
                Text(
                    text = cover.title,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CoverWall(
    covers: List<CoverRef>,
    reveal: RevealState,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 3,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        covers.chunked(columns).forEach { rowCovers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowCovers.forEach { cover ->
                    val index = covers.indexOf(cover)
                    CoverTile(
                        cover = cover,
                        modifier = Modifier
                            .weight(1f)
                            .reveal(reveal.at(3 + index, step = 0.05f, span = 0.35f)),
                        onClick = { onOpen(cover.videoCode) },
                    )
                }
                repeat(columns - rowCovers.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun CoverRow(
    covers: List<CoverRef>,
    reveal: RevealState,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(covers, key = { it.videoCode }) { cover ->
            val index = covers.indexOf(cover)
            Column(
                modifier = Modifier
                    .width(132.dp)
                    .reveal(reveal.at(3 + index, step = 0.05f, span = 0.35f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CoverTile(cover = cover, modifier = Modifier.fillMaxWidth(), onClick = { onOpen(cover.videoCode) })
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = cover.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun HeroCover(
    cover: CoverRef,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.fillMaxWidth(0.72f)) {
            CoverTile(cover = cover, modifier = Modifier.fillMaxWidth(), onClick = onClick)
            if (badge != null) {
                Box(modifier = Modifier.align(Alignment.TopEnd)) { badge() }
            }
        }
    }
}
