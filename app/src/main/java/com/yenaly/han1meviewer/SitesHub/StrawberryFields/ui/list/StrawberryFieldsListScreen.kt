package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsModelInfo
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.screen.RetryableImage

private const val MODEL_VIDEOS_SUFFIX = "&list_type=videos"

@Composable
fun StrawberryFieldsListScreen(
    path: String,
    title: String,
    onBack: () -> Unit,
    onNavigateToPost: (String) -> Unit,
    viewModel: StrawberryFieldsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isModel = path.startsWith("model.php")
    var showVideos by rememberSaveable { mutableStateOf(path.endsWith(MODEL_VIDEOS_SUFFIX)) }
    val effectivePath = if (isModel) {
        path.removeSuffix(MODEL_VIDEOS_SUFFIX) + if (showVideos) MODEL_VIDEOS_SUFFIX else ""
    } else path
    LaunchedEffect(effectivePath) { viewModel.setSource(effectivePath) }
    val gridState = rememberLazyGridState()
    val header: (@Composable () -> Unit)? = if (isModel) {
        {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.model?.let { ModelHeader(it) }
                val setsLabel = stringResource(R.string.strawberryfields_image_sets)
                val videosLabel = stringResource(R.string.strawberryfields_videos)
                SiteChipRow(
                    options = listOf(false, true),
                    selected = showVideos,
                    label = { if (it) videosLabel else setsLabel },
                    onSelect = { showVideos = it },
                    key = { it.toString() },
                    horizontalPadding = 0.dp,
                )
            }
        }
    } else null
    HanimeScaffold(title = state.model?.name?.ifBlank { null } ?: title, onBack = onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            SitePullToRefresh(
                loading = state.isLoading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                StrawberryFieldsCardGrid(
                    header = header,
                    state = state,
                    gridState = gridState,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenPost = onNavigateToPost,
                )
            }
            SiteScrollToTopButton(gridState)
        }
    }
}

@Composable
private fun ModelHeader(model: StrawberryFieldsModelInfo) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RetryableImage(
            model = model.avatarUrl,
            contentDescription = model.name,
            modifier = Modifier.size(96.dp).clip(CircleShape),
            placeholder = painterResource(R.drawable.h_chan_loading),
            error = painterResource(R.drawable.h_chan_load_failed),
            contentScale = ContentScale.Crop,
            imageLoader = StrawberryFieldsImageLoader.get(LocalContext.current),
        )
        Column {
            Text(model.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            model.attributes.forEach { (key, value) ->
                Text(
                    "$key: $value",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
