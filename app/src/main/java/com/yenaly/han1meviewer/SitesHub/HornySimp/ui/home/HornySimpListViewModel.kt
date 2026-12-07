package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpListPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo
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

sealed interface HornySimpListSource {

    data class Path(val path: String) : HornySimpListSource
    data class Search(val query: String) : HornySimpListSource
}

data class HornySimpListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,

    val model: com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelHeader? = null,
)

@HiltViewModel
class HornySimpListViewModel @Inject constructor(
    private val hornySimpRepo: Lazy<HornySimpRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(HornySimpListUiState())
    val state: StateFlow<HornySimpListUiState> = _state.asStateFlow()

    private var source: HornySimpListSource? = null
    private var page = 1
    private var job: Job? = null

    fun setSource(newSource: HornySimpListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        page = 1
        job?.cancel()
        _state.value = HornySimpListUiState(isLoading = true)
        job = viewModelScope.launch {
            fetch(newSource, 1)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = HornySimpListUiState(error = e.message ?: e.javaClass.simpleName)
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

                        val grew = merged.size > old.items.size
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            hasNext = result.hasNext && grew,
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: HornySimpListPage) {
        _state.value = HornySimpListUiState(
            items = result.items,
            hasNext = result.hasNext && result.items.isNotEmpty(),
            model = result.model,
        )
    }

    private suspend fun fetch(src: HornySimpListSource, page: Int): Result<HornySimpListPage> = when (src) {
        is HornySimpListSource.Path -> hornySimpRepo.get().listing(src.path, page)
        is HornySimpListSource.Search -> hornySimpRepo.get().search(src.query, page)
    }
}
