package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.shorts

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsConstants
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsGif
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsNetwork
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsRepo
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.pinchZoomGestures
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.util.SiteImageSaver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen viewer for RedGifs image posts. A post that belongs to a gallery is
 * expanded in place into all of its images the first time it becomes the current page.
 */
@Composable
internal fun RedGifsImageViewer(
    posts: List<RedGifsGif>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    hasMore: Boolean = false,
    onLoadMore: () -> Unit = {},
) {
    if (posts.isEmpty()) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageLoader = remember { RedGifsImageLoader.get(context) }

    val pages = remember { mutableStateListOf<RedGifsGif>() }
    val expanded = remember { HashSet<String>() }
    LaunchedEffect(posts) {
        // Keep already expanded galleries when more posts get appended by paging.
        if (pages.isEmpty()) pages.addAll(posts)
        else {
            val known = pages.map { it.id }.toHashSet()
            val knownGalleries = pages.mapNotNull { it.galleryId }.toHashSet()
            posts.filter { it.id !in known && (it.galleryId == null || it.galleryId !in knownGalleries) }
                .forEach { pages.add(it) }
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, posts.lastIndex),
        pageCount = { pages.size },
    )
    var zoomed by remember { mutableStateOf(false) }
    var controls by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.fap_photo_saved)
    val alreadyMsg = stringResource(R.string.fap_photo_already_saved)

    BackHandler(onBack = onDismiss)
    LaunchedEffect(pagerState.currentPage) {
        zoomed = false
        val page = pagerState.currentPage
        if (hasMore && page >= pages.size - 3) onLoadMore()
        val current = pages.getOrNull(page) ?: return@LaunchedEffect
        val gallery = current.galleryId ?: return@LaunchedEffect
        if (!expanded.add(gallery)) return@LaunchedEffect
        RedGifsRepo.gallery(gallery).onSuccess { images ->
            if (images.size < 2) return@onSuccess
            val at = pages.indexOfFirst { it.galleryId == gallery }
            if (at < 0) return@onSuccess
            pages.removeAt(at)
            pages.addAll(at, images.map { it.copy(galleryId = gallery) })
        }
    }
    LaunchedEffect(controls) {
        if (controls) {
            delay(3000)
            controls = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                userScrollEnabled = !zoomed,
                key = { index -> pages.getOrNull(index)?.id ?: index },
            ) { page ->
                val item = pages.getOrNull(page)
                if (item != null) {
                    ZoomableImage(
                        url = item.hdUrl.ifBlank { item.sdUrl },
                        imageLoader = imageLoader,
                        isActive = pagerState.currentPage == page,
                        onZoomChange = { z -> if (pagerState.currentPage == page) zoomed = z },
                        onTap = { controls = !controls },
                    )
                }
            }

            AnimatedVisibility(visible = controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            if (saving) return@IconButton
                            val item = pages.getOrNull(pagerState.currentPage) ?: return@IconButton
                            saving = true
                            scope.launch {
                                val result = SiteImageSaver.saveOne(
                                    context = context,
                                    url = item.hdUrl.ifBlank { item.sdUrl },
                                    segments = listOf("RedGifs", item.userName.ifBlank { "images" }),
                                    baseName = item.id,
                                    client = RedGifsNetwork.streamClient,
                                    headers = mapOf(
                                        "Referer" to RedGifsConstants.REFERER,
                                        "Origin" to RedGifsConstants.ORIGIN,
                                    ),
                                    title = item.description.ifBlank { null },
                                    sourceUrl = item.pageUrl,
                                )
                                saving = false
                                when (result) {
                                    is SiteImageSaver.SaveResult.Error -> GlobalToasts.show(
                                        result.message, level = GlobalToasts.ToastLevel.ERROR,
                                    )
                                    is SiteImageSaver.SaveResult.Saved -> GlobalToasts.show(
                                        if (result.count > 0) savedMsg else alreadyMsg,
                                        level = GlobalToasts.ToastLevel.SUCCESS,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    ) {
                        if (saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        else Icon(Icons.Default.Download, stringResource(R.string.fap_save_photo), tint = Color.White)
                    }
                    Text(
                        "${pagerState.currentPage + 1} / ${pages.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                            .padding(bottom = 24.dp)
                            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableImage(
    url: String,
    imageLoader: coil3.ImageLoader,
    isActive: Boolean,
    onZoomChange: (Boolean) -> Unit,
    onTap: () -> Unit,
) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    LaunchedEffect(scale, isActive) { if (isActive) onZoomChange(scale > 1.01f) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        RetryableImage(
            model = url,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(url, scale) {
                    detectTapGestures(
                        onTap = { if (scale <= 1.01f) onTap() },
                        onDoubleTap = {
                            if (scale > 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else scale = 2f
                        },
                    )
                }
                .pinchZoomGestures(
                    key = url,
                    scale = { scale },
                    offset = { offset },
                    maxScale = 4f,
                ) { newScale, newOffset ->
                    scale = newScale
                    offset = newOffset
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            placeholder = painterResource(R.drawable.h_chan_loading),
            error = painterResource(R.drawable.h_chan_load_failed),
            contentScale = ContentScale.Fit,
            imageLoader = imageLoader,
        )
    }
}
