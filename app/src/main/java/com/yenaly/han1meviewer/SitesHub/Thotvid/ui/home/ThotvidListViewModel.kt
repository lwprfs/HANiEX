package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidListPage
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidRepo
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

sealed interface ThotvidListSource {

    data class Path(val path: String) : ThotvidListSource
    data class Search(val query: String) : ThotvidListSource
}

data class ThotvidListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ThotvidListViewModel @Inject constructor(
    private val thotvidRepo: Lazy<ThotvidRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(ThotvidListUiState())
    val state: StateFlow<ThotvidListUiState> = _state.asStateFlow()

    private var source: ThotvidListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: ThotvidListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = ThotvidListUiState(isLoading = true)
        job = viewModelScope.launch {
            thotvidRepo.get().videos(firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = ThotvidListUiState(error = e.message ?: e.javaClass.simpleName)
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
            thotvidRepo.get().videos(url)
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

    private fun applyFirst(result: ThotvidListPage) {
        nextUrl = result.nextUrl
        _state.value = ThotvidListUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: ThotvidListSource): String = when (src) {
        is ThotvidListSource.Path -> ThotvidConstants.absUrl(src.path)
        is ThotvidListSource.Search ->
            ThotvidConstants.searchUrl(src.query, ThotvidConstants.SearchType.VIDEOS)
    }
}
