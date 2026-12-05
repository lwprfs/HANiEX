package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.shorts

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.request.ImageRequest
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsConstants
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsSettings
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsGif
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsUser
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsNetwork
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsRepo
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.LocalRedGifsActions
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteAvatar
import com.yenaly.han1meviewer.ui.component.SiteSubscribeButton
import com.yenaly.han1meviewer.ui.component.SiteVerifiedBadge
import com.yenaly.han1meviewer.ui.component.pinchZoomGestures
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.util.SiteImageSaver
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One creator post: a single image, or a gallery whose images are loaded the first time the post
 * is shown. Swiping the pager moves between posts; [index] is the image shown inside this post.
 */
private class ViewerPost(first: RedGifsGif) {
    val key: String = first.galleryId ?: first.id
    var images by mutableStateOf(listOf(first))
    var index by mutableIntStateOf(0)
    private var loaded = first.galleryId == null
    private val lock = Mutex()

    val creator: String get() = images.first().userName

    /** Fills [images] with the whole gallery. Safe to call repeatedly and from several places. */
    suspend fun loadGallery() {
        if (loaded) return
        lock.withLock {
            if (loaded) return
            val rep = images.first()
            val gallery = rep.galleryId ?: run { loaded = true; return }
            RedGifsRepo.gallery(gallery).onSuccess { list ->
                if (list.isNotEmpty()) {
                    images = list.map {
                        it.copy(
                            userName = it.userName.ifBlank { rep.userName },
                            description = it.description.ifBlank { rep.description },
                            tags = it.tags.ifEmpty { rep.tags },
                            galleryId = gallery,
                        )
                    }
                }
                loaded = true
            }
        }
    }
}

/**
 * Full-screen viewer for RedGifs image posts.
 *
 * - Swipe left/right: move to the next/previous creator post.
 * - Tap the left/right edge: previous/next image of the same post (at a post's edge it moves on
 *   to the neighbouring post). Tap the middle to show/hide the details.
 * - The images of a post advance by themselves after the interval from the RedGifs settings.
 * - Download saves every image of the current post, not the whole feed.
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
    val actions = LocalRedGifsActions.current

    val groups = remember {
        // Filled right away so the pager can open on the tapped post.
        mutableStateListOf<ViewerPost>().also { list ->
            val seen = HashSet<String>()
            posts.forEach { gif -> if (seen.add(gif.galleryId ?: gif.id)) list.add(ViewerPost(gif)) }
        }
    }
    LaunchedEffect(posts) {
        // Keep the posts that are already open when paging appends more of them.
        val known = groups.map { it.key }.toHashSet()
        posts.forEach { gif ->
            val key = gif.galleryId ?: gif.id
            if (known.add(key)) groups.add(ViewerPost(gif))
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, posts.lastIndex),
        pageCount = { groups.size },
    )
    var zoomed by remember { mutableStateOf(false) }
    var controls by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    val intervalSeconds = remember { RedGifsSettings.imageIntervalSeconds }
    val savedMsg = stringResource(R.string.fap_photo_saved)
    val alreadyMsg = stringResource(R.string.fap_photo_already_saved)
    val savedPostMsg = stringResource(R.string.redgifs_post_saved)

    BackHandler(onBack = onDismiss)
    LaunchedEffect(pagerState.currentPage) {
        zoomed = false
        val page = pagerState.currentPage
        if (hasMore && page >= groups.size - 3) onLoadMore()
        groups.getOrNull(page)?.loadGallery()
        groups.getOrNull(page + 1)?.loadGallery()
    }

    fun savePost(post: ViewerPost) {
        if (saving) return
        saving = true
        scope.launch {
            post.loadGallery()
            val images = post.images
            val first = images.first()
            val result = SiteImageSaver.saveBatch(
                context = context,
                urls = images.map { it.hdUrl.ifBlank { it.sdUrl } },
                segments = listOf("RedGifs", post.creator.ifBlank { "images" }),
                baseName = first.id,
                client = RedGifsNetwork.streamClient,
                headers = mapOf(
                    "Referer" to RedGifsConstants.REFERER,
                    "Origin" to RedGifsConstants.ORIGIN,
                ),
                onProgress = null,
                title = first.description.ifBlank { null },
                sourceUrl = first.pageUrl,
            )
            saving = false
            when (result) {
                is SiteImageSaver.SaveResult.Error -> GlobalToasts.show(
                    result.message, level = GlobalToasts.ToastLevel.ERROR,
                )
                is SiteImageSaver.SaveResult.Saved -> GlobalToasts.show(
                    when {
                        result.count > 1 -> String.format(savedPostMsg, result.count)
                        result.count == 1 -> savedMsg
                        else -> alreadyMsg
                    },
                    level = GlobalToasts.ToastLevel.SUCCESS,
                )
            }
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
                key = { index -> groups.getOrNull(index)?.key ?: index },
            ) { page ->
                val post = groups.getOrNull(page)
                if (post != null) {
                    PostPage(
                        post = post,
                        page = page,
                        pagerState = pagerState,
                        controls = controls,
                        intervalSeconds = intervalSeconds,
                        imageLoader = imageLoader,
                        onZoomChange = { z -> if (pagerState.currentPage == page) zoomed = z },
                        onToggleControls = { controls = !controls },
                        onOpenCreator = { name ->
                            onDismiss()
                            actions.openCreator(name)
                        },
                        onOpenTag = { tag ->
                            onDismiss()
                            actions.openTag(tag)
                        },
                        onSave = { savePost(post) },
                    )
                }
            }

            AnimatedVisibility(visible = controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.TopStart).statusBarsPadding()
                            .padding(start = 12.dp, top = 22.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
                    }
                    IconButton(
                        onClick = { groups.getOrNull(pagerState.currentPage)?.let(::savePost) },
                        modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding()
                            .padding(end = 12.dp, top = 22.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    ) {
                        if (saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        else Icon(Icons.Default.Download, stringResource(R.string.redgifs_save_post_images), tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun PostPage(
    post: ViewerPost,
    page: Int,
    pagerState: PagerState,
    controls: Boolean,
    intervalSeconds: Int,
    imageLoader: coil3.ImageLoader,
    onZoomChange: (Boolean) -> Unit,
    onToggleControls: () -> Unit,
    onOpenCreator: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onSave: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active = pagerState.currentPage == page
    val images = post.images
    val index = post.index.coerceIn(0, images.lastIndex)
    val current = images[index]
    var zoomed by remember { mutableStateOf(false) }

    fun goToPage(target: Int) {
        if (target in 0 until pagerState.pageCount) scope.launch { pagerState.animateScrollToPage(target) }
    }

    // Read the live state when tapping so a tap never works on an outdated image list.
    fun previous() {
        if (post.index > 0) post.index-- else goToPage(page - 1)
    }

    fun next() {
        if (post.index < post.images.lastIndex) post.index++ else goToPage(page + 1)
    }

    // Slideshow: move to the next image of this post when the timer runs out.
    val progress = remember { Animatable(0f) }
    LaunchedEffect(post.index, active, zoomed, intervalSeconds, images.size) {
        progress.snapTo(0f)
        val isLast = post.index >= post.images.lastIndex
        if (!active || zoomed || intervalSeconds <= 0 || isLast) return@LaunchedEffect
        progress.animateTo(1f, tween(intervalSeconds * 1000, easing = LinearEasing))
        post.index = (post.index + 1).coerceAtMost(post.images.lastIndex)
    }

    // Warm the cache with the next image so the slideshow does not stall.
    LaunchedEffect(index, images) {
        images.getOrNull(index + 1)?.let { n ->
            imageLoader.enqueue(
                ImageRequest.Builder(context).data(n.hdUrl.ifBlank { n.sdUrl }).build(),
            )
        }
    }

    var user by remember(post.creator) { mutableStateOf(RedGifsRepo.cachedUser(post.creator)) }
    var followed by remember(post.creator) { mutableStateOf(RedGifsRepo.isFollowingCached(post.creator)) }
    var followBusy by remember { mutableStateOf(false) }
    val loginMsg = stringResource(R.string.site_shorts_login_required)
    val failedMsg = stringResource(R.string.site_shorts_action_failed)
    LaunchedEffect(post.creator) {
        if (post.creator.isBlank()) return@LaunchedEffect
        if (user == null) RedGifsRepo.user(post.creator).onSuccess { user = it }
        if (RedGifsAuth.isLoggedIn) followed = RedGifsRepo.followingNames().contains(post.creator.lowercase())
    }

    Box(Modifier.fillMaxSize()) {
        Crossfade(targetState = index, animationSpec = tween(180), label = "post_image") { i ->
            val item = images.getOrNull(i) ?: current
            ZoomableImage(
                url = item.hdUrl.ifBlank { item.sdUrl },
                imageLoader = imageLoader,
                isActive = active,
                onZoomChange = { z ->
                    zoomed = z
                    onZoomChange(z)
                },
                onTap = { fraction ->
                    when {
                        fraction < 0.3f -> previous()
                        fraction > 0.7f -> next()
                        else -> onToggleControls()
                    }
                },
            )
        }

        if (images.size > 1) {
            Row(
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                images.indices.forEach { i ->
                    Box(
                        Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.3f)),
                    ) {
                        val fill = when {
                            i < index -> 1f
                            i == index -> progress.value
                            else -> 0f
                        }
                        // The current image shows a solid bar when there is no timer running.
                        val shown = if (i == index && (intervalSeconds <= 0 || index >= images.lastIndex)) 1f else fill
                        Box(Modifier.fillMaxWidth(shown).height(3.dp).background(Color.White))
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 56.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (post.creator.isNotBlank()) {
                    CreatorRow(
                        name = post.creator,
                        user = user,
                        verified = current.verified || user?.verified == true,
                        followed = followed,
                        followBusy = followBusy,
                        imageLoader = imageLoader,
                        onOpen = { onOpenCreator(post.creator) },
                        onFollow = {
                            if (followBusy) return@CreatorRow
                            if (!RedGifsAuth.isLoggedIn) {
                                GlobalToasts.show(loginMsg, level = GlobalToasts.ToastLevel.ERROR)
                                return@CreatorRow
                            }
                            followBusy = true
                            scope.launch {
                                RedGifsRepo.setFollowing(post.creator, !followed)
                                    .onSuccess { followed = !followed }
                                    .onFailure {
                                        GlobalToasts.show(
                                            it.message ?: failedMsg,
                                            level = GlobalToasts.ToastLevel.ERROR,
                                        )
                                    }
                                followBusy = false
                            }
                        },
                    )
                }
                if (current.description.isNotBlank()) {
                    var expanded by remember(current.id) { mutableStateOf(false) }
                    Text(
                        current.description,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (expanded) 12 else 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { expanded = !expanded },
                    )
                }
                if (current.tags.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(current.tags.take(14)) { tag ->
                            Text(
                                "#$tag",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .clickable { onOpenTag(tag) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    StatChip(Icons.Filled.Image, "${index + 1}/${images.size}")
                    if (current.likes > 0) StatChip(Icons.Filled.Favorite, compactCount(current.likes))
                    if (current.views > 0) StatChip(Icons.Filled.Visibility, compactCount(current.views))
                    Spacer(Modifier.weight(1f))
                    if (images.size > 1) {
                        Text(
                            stringResource(R.string.redgifs_save_post_images),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable(onClick = onSave)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorRow(
    name: String,
    user: RedGifsUser?,
    verified: Boolean,
    followed: Boolean,
    followBusy: Boolean,
    imageLoader: coil3.ImageLoader,
    onOpen: () -> Unit,
    onFollow: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SiteAvatar(url = user?.avatarUrl, name = name, size = 44.dp, imageLoader = imageLoader)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        user?.displayName?.takeIf { it.isNotBlank() } ?: name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (verified) SiteVerifiedBadge(size = 16.dp)
                }
                val followers = user?.followers ?: 0L
                Text(
                    if (followers > 0) "@$name · ${compactCount(followers)} ${stringResource(R.string.redgifs_followers)}"
                    else "@$name",
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SiteSubscribeButton(subscribed = followed, busy = followBusy, onClick = onFollow)
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
        Text(text, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelMedium)
    }
}

private fun compactCount(n: Long): String = when {
    n >= 1_000_000 -> String.format("%.1fM", n / 1_000_000.0)
    n >= 1_000 -> String.format("%.1fK", n / 1_000.0)
    else -> n.toString()
}

@Composable
private fun ZoomableImage(
    url: String,
    imageLoader: coil3.ImageLoader,
    isActive: Boolean,
    onZoomChange: (Boolean) -> Unit,
    /** Gets the horizontal tap position as a fraction (0 = left edge, 1 = right edge) of the image area. */
    onTap: (Float) -> Unit,
) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    val tapHandler by rememberUpdatedState(onTap)
    LaunchedEffect(scale, isActive) { if (isActive) onZoomChange(scale > 1.01f) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        RetryableImage(
            model = url,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(url, scale) {
                    detectTapGestures(
                        onTap = { pos ->
                            if (scale <= 1.01f && size.width > 0) tapHandler(pos.x / size.width)
                        },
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
