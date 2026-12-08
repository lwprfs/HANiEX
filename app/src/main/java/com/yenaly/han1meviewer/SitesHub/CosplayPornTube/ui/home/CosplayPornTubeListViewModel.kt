package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeListPage
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface CosplayPornTubeListSource {

    data class Path(val path: String) : CosplayPornTubeListSource
    data class Search(val query: String) : CosplayPornTubeListSource
}

data class CosplayPornTubeListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class CosplayPornTubeListViewModel @Inject constructor(
    private val cosplayPornTubeRepo: Lazy<CosplayPornTubeRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(CosplayPornTubeListUiState())
    val state: StateFlow<CosplayPornTubeListUiState> = _state.asStateFlow()

    private var source: CosplayPornTubeListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: CosplayPornTubeListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = CosplayPornTubeListUiState(isLoading = true)
        job = viewModelScope.launch {
            cosplayPornTubeRepo.get().videos(firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = CosplayPornTubeListUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val url = nextUrl ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            cosplayPornTubeRepo.get().videos(url)
                .onSuccess { result ->
                    nextUrl = result.nextUrl?.takeIf { it != url }
                    _state.update { old ->
                        val merged = (old.items + result.items).distinctBy { it.videoCode }
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            hasNext = nextUrl != null && result.items.isNotEmpty(),
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: CosplayPornTubeListPage) {
        nextUrl = result.nextUrl
        _state.value = CosplayPornTubeListUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: CosplayPornTubeListSource): String = when (src) {
        is CosplayPornTubeListSource.Path -> CosplayPornTubeConstants.absUrl(src.path)
        is CosplayPornTubeListSource.Search ->
            CosplayPornTubeConstants.searchUrl(src.query)
    }
}
