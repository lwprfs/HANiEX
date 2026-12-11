package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsListPage
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsRepo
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

sealed interface CamCapsListSource {

    data class Path(val path: String) : CamCapsListSource
    data class Search(val query: String) : CamCapsListSource
}

data class CamCapsListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class CamCapsListViewModel @Inject constructor(
    private val camCapsRepo: Lazy<CamCapsRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(CamCapsListUiState())
    val state: StateFlow<CamCapsListUiState> = _state.asStateFlow()

    private var source: CamCapsListSource? = null
    private var page = 1
    private var job: Job? = null

    fun setSource(newSource: CamCapsListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        page = 1
        job?.cancel()
        _state.value = CamCapsListUiState(isLoading = true)
        job = viewModelScope.launch {
            fetch(newSource, 1)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = CamCapsListUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val src = source ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            val next = page + 1
            fetch(src, next)
                .onSuccess { result ->
                    page = next
                    _state.update { old ->
                        val merged = (old.items + result.items).distinctBy { it.videoCode }
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            hasNext = result.hasNext && result.items.isNotEmpty(),
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: CamCapsListPage) {
        _state.value = CamCapsListUiState(
            items = result.items,
            hasNext = result.hasNext && result.items.isNotEmpty(),
        )
    }

    private suspend fun fetch(src: CamCapsListSource, page: Int): Result<CamCapsListPage> = when (src) {
        is CamCapsListSource.Path -> camCapsRepo.get().listing(src.path, page)
        is CamCapsListSource.Search -> camCapsRepo.get().search(src.query, page)
    }
}
