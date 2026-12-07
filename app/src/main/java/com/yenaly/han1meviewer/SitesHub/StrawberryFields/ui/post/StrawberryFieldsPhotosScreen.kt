package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.post

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsSettings
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsRepo
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list.STRAWBERRYFIELDS_CARD_RATIO
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.components.rememberFapFolderImageGate
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.util.SiteImageSaver
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

@HiltViewModel
class StrawberryFieldsPhotosViewModel @Inject constructor(
    private val strawberryFieldsRepo: Lazy<StrawberryFieldsRepo>,
) : ViewModel() {
    private val _state = MutableStateFlow<StrawberryFieldsDetailState>(StrawberryFieldsDetailState.Loading)
    val state: StateFlow<StrawberryFieldsDetailState> = _state.asStateFlow()

    private var slug = ""
    private var job: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && this.slug == slug && _state.value is StrawberryFieldsDetailState.Success) return
        this.slug = slug
        job?.cancel()
        _state.value = StrawberryFieldsDetailState.Loading
        job = viewModelScope.launch {
            val result = if (force) strawberryFieldsRepo.get().detail(slug) else strawberryFieldsRepo.get().detailCached(slug)
            result
                .onSuccess { _state.value = StrawberryFieldsDetailState.Success(it) }
                .onFailure { _state.value = StrawberryFieldsDetailState.Error(it.message ?: it.javaClass.simpleName) }
        }
    }
}

@Composable
fun StrawberryFieldsPhotosScreen(
    slug: String,
    onBack: () -> Unit,
    viewModel: StrawberryFieldsPhotosViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageGate = rememberFapFolderImageGate()
    val imageLoader = StrawberryFieldsImageLoader.get(context)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var viewerIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var savingAll by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.fap_photo_saved)

    LaunchedEffect(slug) { viewModel.load(slug) }

    val detail = (state as? StrawberryFieldsDetailState.Success)?.detail

    fun saveAll() {
        val info = detail ?: return
        if (savingAll || info.photos.isEmpty()) return
        imageGate {
            savingAll = true
            scope.launch {
                val result = SiteImageSaver.instance().saveBatch(
                    context = context,
                    urls = info.photos,
                    segments = listOf("StrawberryFields", strawberryFieldsSafeName(info.title)),
                    baseName = "photo",
                    client = StrawberryFieldsImageLoader.downloadClient(),
                    headers = StrawberryFieldsImageLoader.downloadHeaders(info.pageUrl),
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
        if (detail != null) {
            StrawberryFieldsPhotoViewer(
                photos = detail.photos,
                initialIndex = start,
                title = detail.title,
                pageUrl = detail.pageUrl,
                onDismiss = { viewerIndex = null },
            )
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = {
                    Text(
                        text = if (detail != null) stringResource(R.string.strawberryfields_section_photos, detail.photos.size)
                        else stringResource(R.string.strawberryfields_section_photos, 0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { SiteBackButton(onClick = onBack) },
                actions = {
                    IconButton(enabled = detail != null && !savingAll, onClick = { saveAll() }) {
                        if (savingAll) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Download, stringResource(R.string.xhamster_download_all))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                is StrawberryFieldsDetailState.Loading -> SiteLoadingContent()
                is StrawberryFieldsDetailState.Error -> SiteErrorContent(
                    message = s.message,
                    onRetry = { viewModel.load(slug, force = true) },
                )
                is StrawberryFieldsDetailState.Success -> {
                    val columns = remember { StrawberryFieldsSettings.photoColumns }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 8.dp, top = 8.dp, end = 8.dp,
                            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(s.detail.photos, key = { index, _ -> "photo_$index" }) { index, url ->
                            RetryableImage(
                                model = s.detail.thumbs.getOrElse(index) { url },
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(STRAWBERRYFIELDS_CARD_RATIO)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewerIndex = index },
                                placeholder = painterResource(R.drawable.h_chan_loading),
                                error = painterResource(R.drawable.h_chan_load_failed),
                                contentScale = ContentScale.Crop,
                                imageLoader = imageLoader,
                            )
                        }
                    }
                }
            }
        }
    }
}
