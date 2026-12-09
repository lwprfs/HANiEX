package com.yenaly.han1meviewer.SitesHub.XFetish.ui.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.components.rememberFapFolderImageGate
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishImageLoader
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishAlbum
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteInfoRow
import com.yenaly.han1meviewer.ui.component.SiteInfoValue
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.component.SiteVideoInfoBox
import com.yenaly.han1meviewer.ui.component.SiteVideoMetaRow
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader
import com.yenaly.han1meviewer.ui.component.SiteVideoTags
import com.yenaly.han1meviewer.ui.component.SiteVideoTitle
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.util.SiteImageSaver
import kotlinx.coroutines.launch

private const val PHOTO_COLUMNS = 3

@Composable
fun XFetishAlbumScreen(
    code: String,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenList: (title: String, path: String) -> Unit,
    onSearch: (String) -> Unit,
    viewModel: XFetishAlbumViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageGate = rememberFapFolderImageGate()
    val imageLoader = XFetishImageLoader.get(context)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var viewerIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var savingAll by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.fap_photo_saved)

    LaunchedEffect(code) { viewModel.load(code) }

    val album: XFetishAlbum? = (state as? XFetishAlbumState.Success)?.album

    fun saveAll() {
        val info = album ?: return
        if (savingAll || info.photos.isEmpty()) return
        imageGate {
            savingAll = true
            scope.launch {
                val result = SiteImageSaver.instance().saveBatch(
                    context = context,
                    urls = info.photos,
                    segments = listOf("X-Fetish", xfetishSafeName(info.title)),
                    baseName = "photo",
                    client = XFetishImageLoader.downloadClient(),
                    headers = XFetishImageLoader.downloadHeaders(info.pageUrl),
                    onProgress = null,
                )
                savingAll = false
                when (result) {
                    is SiteImageSaver.SaveResult.Error ->
                        GlobalToasts.show(result.message, level = GlobalToasts.ToastLevel.ERROR)
                    is SiteImageSaver.SaveResult.Saved -> GlobalToasts.show(
                        "$savedMsg (${result.count})", level = GlobalToasts.ToastLevel.SUCCESS,
                    )
                }
            }
        }
    }

    viewerIndex?.let { start ->
        if (album != null) {
            XFetishPhotoViewer(
                photos = album.photos,
                initialIndex = start,
                title = album.title,
                pageUrl = album.pageUrl,
                onDismiss = { viewerIndex = null },
            )
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = {
                    Text(
                        text = album?.title ?: stringResource(R.string.xfetish_albums),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { SiteBackButton(onClick = onBack) },
                actions = {
                    IconButton(enabled = album != null && !savingAll, onClick = { saveAll() }) {
                        if (savingAll) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Download, stringResource(R.string.xhamster_download_all))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                is XFetishAlbumState.Loading -> SiteLoadingContent()
                is XFetishAlbumState.Error -> SiteErrorContent(
                    message = s.message,
                    onRetry = { viewModel.retry() },
                )
                is XFetishAlbumState.Success -> {
                    val a = s.album
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(PHOTO_COLUMNS),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 8.dp, top = 8.dp, end = 8.dp,
                            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SiteVideoTitle(title = a.title)
                                SiteVideoMetaRow(
                                    views = a.views.takeIf { it.isNotBlank() }
                                        ?.let { stringResource(R.string.xfetish_views, it) },
                                    date = a.date.takeIf { it.isNotBlank() },
                                    extras = listOf(Icons.Default.PhotoLibrary to stringResource(R.string.xfetish_photos_count, a.imageCount)),
                                )
                                SiteVideoInfoBox(
                                    rows = listOf(
                                        SiteInfoRow(
                                            label = stringResource(R.string.xfetish_models),
                                            values = a.models.map { m ->
                                                SiteInfoValue(
                                                    text = m.title,
                                                    onClick = { onOpenList(m.title, m.listingPath) },
                                                )
                                            },
                                        ),
                                    ),
                                )
                                SiteVideoTags(
                                    tags = a.tags.map { it.title },
                                    onTagClick = { title ->
                                        a.tags.firstOrNull { it.title == title }
                                            ?.let { onOpenList(it.title, it.listingPath) }
                                    },
                                )
                            }
                        }
                        itemsIndexed(a.photos, key = { index, _ -> "photo_$index" }) { index, url ->
                            RetryableImage(
                                model = a.thumbs.getOrNull(index)?.takeIf { it.isNotBlank() } ?: url,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewerIndex = index },
                                placeholder = painterResource(R.drawable.h_chan_loading),
                                error = painterResource(R.drawable.h_chan_load_failed),
                                contentScale = ContentScale.Crop,
                                imageLoader = imageLoader,
                            )
                        }
                        if (a.related.isNotEmpty()) {
                            item(key = "related_header", span = { GridItemSpan(maxLineSpan) }) {
                                SiteVideoSectionHeader(title = stringResource(R.string.xfetish_related_albums))
                            }
                            itemsIndexed(a.related, key = { _, e -> "related_${e.path}" }) { _, e ->
                                SiteVideoCard(
                                    title = e.title,
                                    coverUrl = e.coverUrl,
                                    onClick = { e.albumCode?.let(onOpenAlbum) },
                                    aspectRatio = 3f / 4f,
                                    bottomStartBadge = e.countLabel.takeIf { it.isNotBlank() },
                                    imageLoader = imageLoader,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
