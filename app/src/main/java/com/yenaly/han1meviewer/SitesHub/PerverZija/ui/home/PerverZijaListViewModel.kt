package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaListPage
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface PerverZijaSource {

    data class Path(val path: String) : PerverZijaSource
    data class Search(val query: String) : PerverZijaSource
}

data class PerverZijaListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PerverZijaListViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(PerverZijaListUiState())
    val state: StateFlow<PerverZijaListUiState> = _state.asStateFlow()

    private var source: PerverZijaSource? = null
    private var page = 1
    private var job: Job? = null

    fun setSource(newSource: PerverZijaSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        page = 1
        job?.cancel()
        _state.value = PerverZijaListUiState(isLoading = true)
        job = viewModelScope.launch {
            fetch(newSource, 1)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = PerverZijaListUiState(error = e.message ?: e.javaClass.simpleName)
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

    private fun applyFirst(result: PerverZijaListPage) {
        _state.value = PerverZijaListUiState(
            items = result.items,
            hasNext = result.hasNext && result.items.isNotEmpty(),
        )
    }

    private suspend fun fetch(src: PerverZijaSource, page: Int): Result<PerverZijaListPage> = when (src) {
        is PerverZijaSource.Path -> PerverZijaRepo.listing(src.path, page)
        is PerverZijaSource.Search -> PerverZijaRepo.search(src.query, page)
    }
}
