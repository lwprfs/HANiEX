package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsImageLoader
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsCategory
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsRepo
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CamCapsCategoriesUiState(
    val items: List<CamCapsCategory> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class CamCapsCategoriesViewModel @Inject constructor(
    private val camCapsRepo: Lazy<CamCapsRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(CamCapsCategoriesUiState())
    val state: StateFlow<CamCapsCategoriesUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun load(force: Boolean = false) {
        if (!force && _state.value.items.isNotEmpty()) return
        job?.cancel()
        _state.value = CamCapsCategoriesUiState(isLoading = true)
        job = viewModelScope.launch {
            camCapsRepo.get().categories()
                .onSuccess { _state.value = CamCapsCategoriesUiState(items = it) }
                .onFailure {
                    _state.value = CamCapsCategoriesUiState(error = it.message ?: it.javaClass.simpleName)
                }
        }
    }
}

@Composable
fun CamCapsCategoriesScreen(
    onBack: () -> Unit,
    onOpenCategory: (title: String, path: String) -> Unit,
    viewModel: CamCapsCategoriesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    val imageLoader = CamCapsImageLoader.get(LocalContext.current)

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.camcaps_categories),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        val gridState = rememberLazyGridState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SitePullToRefresh(
                loading = state.isLoading,
                onRefresh = { viewModel.load(force = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            state.isLoading -> SiteLoadingContent()
                            state.error != null -> SiteErrorContent(
                                message = state.error,
                                onRetry = { viewModel.load(force = true) },
                            )

                            else -> SiteEmptyContent(hint = stringResource(R.string.camcaps_nothing_here))
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(rememberVideoGridColumns()),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.items, key = { it.path }) { category ->
                            SiteVideoCard(
                                title = category.name,
                                coverUrl = category.coverUrl,
                                onClick = { onOpenCategory(category.name, category.path) },
                                aspectRatio = 16f / 9f,
                                subtitle = category.count.takeIf { it.isNotBlank() },
                                imageLoader = imageLoader,
                            )
                        }
                    }
                }
            }
            SiteScrollToTopButton(gridState)
        }
    }
}
