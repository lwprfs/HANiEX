package com.yenaly.han1meviewer.SitesHub.PornOne.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneListPage
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneRepo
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

sealed interface PornOneListSource {

    data class Path(val path: String) : PornOneListSource
    data class Search(val query: String) : PornOneListSource
}

data class PornOneListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PornOneListViewModel @Inject constructor(
    private val pornOneRepo: Lazy<PornOneRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PornOneListUiState())
    val state: StateFlow<PornOneListUiState> = _state.asStateFlow()

    private var source: PornOneListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: PornOneListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = PornOneListUiState(isLoading = true)
        job = viewModelScope.launch {
            pornOneRepo.get().videos(firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = PornOneListUiState(error = e.message ?: e.javaClass.simpleName)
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
            pornOneRepo.get().videos(url)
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

    private fun applyFirst(result: PornOneListPage) {
        nextUrl = result.nextUrl
        _state.value = PornOneListUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: PornOneListSource): String = when (src) {
        is PornOneListSource.Path -> PornOneConstants.absUrl(src.path)
        is PornOneListSource.Search ->
            PornOneConstants.searchUrl(src.query)
    }
}
