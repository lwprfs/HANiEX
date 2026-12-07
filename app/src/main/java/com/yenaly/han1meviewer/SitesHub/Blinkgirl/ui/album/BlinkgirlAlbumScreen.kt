package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.album

import com.yenaly.han1meviewer.ui.component.ColorfulTagChip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlDownloads
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlImageLoader
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlinkgirlAlbumScreen(
    code: String,
    onBack: () -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onNavigateToCategory: (url: String, title: String) -> Unit,
    onOpenPhotos: () -> Unit = {},
    viewModel: BlinkgirlAlbumViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val imageLoader = BlinkgirlImageLoader.get(context)
    val columns = rememberVideoGridColumns().coerceAtLeast(2)

    LaunchedEffect(code) { viewModel.load(code) }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(state.title.ifBlank { stringResource(R.string.blinkgirl_album) }, maxLines = 1) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> SiteLoadingContent()
                state.error != null -> SiteErrorContent(
                    message = state.error.orEmpty(),
                    onRetry = { viewModel.retry() },
                )
                else -> {
                    val photoCount = state.photoCount ?: state.photos.size
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp, top = 12.dp, end = 12.dp,
                            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = state.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.blinkgirl_photos_count, photoCount),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        item(key = "actions", span = { GridItemSpan(maxLineSpan) }) {
                            SiteVideoActionBar(
                                site = SiteType.BLINKGIRL,
                                videoCode = state.code,
                                title = state.title,
                                coverUrl = state.coverUrl,
                                webUrl = state.pageUrl,
                                onDownloadClick = {
                                    BlinkgirlDownloads.downloadAllPhotos(
                                        context = context,
                                        title = state.title,
                                        urls = state.photos.map { it.url },
                                    )
                                },
                            )
                        }

                        if (state.categories.isNotEmpty()) {
                            item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    state.categories.forEach { cat ->
                                        ColorfulTagChip(
                                            text = cat.title,
                                            onClick = { onNavigateToCategory(cat.url, cat.title) },
                                        )
                                    }
                                }
                            }
                        }

                        state.photos.firstOrNull()?.let { first ->
                            item(key = "preview", span = { GridItemSpan(maxLineSpan) }) {
                                AsyncImage(
                                    model = first.url,
                                    contentDescription = null,
                                    imageLoader = imageLoader,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.8f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenPhotos() },
                                )
                            }
                        }

                        item(key = "photos_entry", span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(16.dp)).clickable { onOpenPhotos() }) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "${stringResource(R.string.blinkgirl_section_photos)} ($photoCount)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                    }
                                }
                            }
                        }

                        if (state.related.isNotEmpty()) {
                            item(key = "related_header", span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = stringResource(R.string.blinkgirl_section_related),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                            items(state.related, key = { "related_" + it.videoCode }) { rel ->
                                SiteVideoCard(
                                    title = rel.title,
                                    coverUrl = rel.coverUrl,
                                    onClick = { onNavigateToAlbum(rel.videoCode) },
                                    aspectRatio = 2f / 3f,
                                    bottomStartBadge = rel.duration,
                                    imageLoader = imageLoader,
                                    imageCard = true,
                                    playlistCode = rel.videoCode,
                                    playlistSite = SiteType.BLINKGIRL,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
