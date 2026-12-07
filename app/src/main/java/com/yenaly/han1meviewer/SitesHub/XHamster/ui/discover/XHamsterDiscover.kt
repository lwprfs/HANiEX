package com.yenaly.han1meviewer.SitesHub.XHamster.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterImageLoader
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterSession
import com.yenaly.han1meviewer.SitesHub.XHamster.data.model.XHamsterChannel
import com.yenaly.han1meviewer.SitesHub.XHamster.data.model.XHamsterCreator
import com.yenaly.han1meviewer.SitesHub.XHamster.data.model.XHamsterFeedItem
import com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterAuth
import com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterRepo
import com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterUserRepo
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class XHamsterDiscoverActions(
    val onOpenCreator: (path: String, title: String) -> Unit,
    val onOpenChannel: (path: String, title: String) -> Unit,
    val onOpenVideo: (String) -> Unit,
    val onSeeCreators: () -> Unit,
    val onSeeChannels: () -> Unit,
    val onSeeSubscriptions: () -> Unit,
)

data class XHamsterDiscoverState(
    val creators: List<XHamsterCreator> = emptyList(),
    val channels: List<XHamsterChannel> = emptyList(),
    val feed: List<XHamsterFeedItem> = emptyList(),
)

@HiltViewModel
class XHamsterDiscoverViewModel @Inject constructor(
    private val xHamsterAuth: Lazy<XHamsterAuth>,
    private val xHamsterRepo: Lazy<XHamsterRepo>,
    private val xHamsterSession: Lazy<XHamsterSession>,
    private val xHamsterUserRepo: Lazy<XHamsterUserRepo>,
) : ViewModel() {
    private val _state = MutableStateFlow(
        if (cacheEpoch == xHamsterSession.get().epoch.value) cache ?: XHamsterDiscoverState()
        else XHamsterDiscoverState()
    )
    val state: StateFlow<XHamsterDiscoverState> = _state.asStateFlow()

    private var seenEpoch = xHamsterSession.get().epoch.value

    init {
        if (cache == null || cacheEpoch != seenEpoch) {
            cache = null
            load()
        }
        viewModelScope.launch {
            xHamsterSession.get().epoch.collect { epoch ->
                if (epoch != seenEpoch) {
                    seenEpoch = epoch
                    cache = null
                    _state.value = XHamsterDiscoverState()
                    load()
                }
            }
        }
    }

    private fun load() {
        val epoch = seenEpoch
        viewModelScope.launch {
            val creators = xHamsterRepo.get().creators(XHamsterConstants.listUrl("/creators"))
                .getOrNull()?.items.orEmpty().take(24)
            _state.value = _state.value.copy(creators = creators)
        }
        viewModelScope.launch {
            val channels = xHamsterRepo.get().channels(XHamsterConstants.listUrl("/channels"))
                .getOrNull()?.items.orEmpty().take(24)
            _state.value = _state.value.copy(channels = channels)
        }
        if (xHamsterAuth.get().isLoggedIn) viewModelScope.launch {
            val feed = xHamsterUserRepo.get().newsFeed().getOrNull().orEmpty().take(12)
            _state.value = _state.value.copy(feed = feed)
            cache = _state.value
            cacheEpoch = epoch
        }
    }

    private companion object {
        @Volatile
        var cache: XHamsterDiscoverState? = null

        @Volatile
        var cacheEpoch: Int = 0
    }
}

@Composable
private fun StripTitle(text: String, onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = onSeeAll) { Text(stringResource(R.string.xhamster_see_all)) }
    }
}

@Composable
fun XHamsterDiscoverStrips(
    actions: XHamsterDiscoverActions,
    showFeed: Boolean = true,
    viewModel: XHamsterDiscoverViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loader = XHamsterImageLoader.get(LocalContext.current)
    val showCreators = com.yenaly.han1meviewer.SitesHub.XHamster.common.rememberXHamsterFlag(
        com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterSettings.KEY_SHOW_TOP_CREATORS,
    )
    val showChannels = com.yenaly.han1meviewer.SitesHub.XHamster.common.rememberXHamsterFlag(
        com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterSettings.KEY_SHOW_CHANNELS,
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (showCreators && state.creators.isNotEmpty()) {
            StripTitle(stringResource(R.string.xhamster_top_creators), actions.onSeeCreators)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.creators, key = { it.path }) { c ->
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { actions.onOpenCreator(c.path, c.name) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        RetryableImage(
                            model = c.avatarUrl,
                            modifier = Modifier.size(56.dp).clip(CircleShape),
                            placeholder = painterResource(R.drawable.h_chan_loading),
                            error = painterResource(R.drawable.h_chan_load_failed),
                            contentScale = ContentScale.Crop,
                            imageLoader = loader,
                        )
                        Text(
                            c.name, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        if (showChannels && state.channels.isNotEmpty()) {
            StripTitle(stringResource(R.string.xhamster_channels), actions.onSeeChannels)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.channels, key = { it.path }) { ch ->
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { actions.onOpenChannel(ch.path, ch.name) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        RetryableImage(
                            model = ch.logoUrl,
                            modifier = Modifier.size(56.dp).clip(CircleShape),
                            placeholder = painterResource(R.drawable.h_chan_loading),
                            error = painterResource(R.drawable.h_chan_load_failed),
                            contentScale = ContentScale.Crop,
                            imageLoader = loader,
                        )
                        Text(
                            ch.name, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        if (showFeed && state.feed.isNotEmpty()) {
            StripTitle(stringResource(R.string.xhamster_subscriptions_feed), actions.onSeeSubscriptions)
            LazyRow(
                contentPadding = PaddingValues(end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.feed, key = { it.video.videoCode }) { item ->
                    SiteVideoCard(
                        title = item.video.title,
                        coverUrl = item.video.coverUrl,
                        onClick = { actions.onOpenVideo(item.video.videoCode) },
                        modifier = Modifier.width(200.dp),
                        views = item.video.views,
                        duration = item.video.duration,
                        subtitle = item.authorName,
                        isWatched = item.video.watched == true,
                        imageLoader = loader,
                    )
                }
            }
        }
    }
}
