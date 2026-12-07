package com.yenaly.han1meviewer.SitesHub.JavMost.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostListPage
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface JavMostSource {
    data class Listing(val type: String, val group: String) : JavMostSource
    data class Search(val query: String) : JavMostSource
}

data class JavMostListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class JavMostListViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(JavMostListUiState())
    val state: StateFlow<JavMostListUiState> = _state.asStateFlow()

    private var source: JavMostSource? = null
    private var page = 1
    private var job: Job? = null

    fun setSource(newSource: JavMostSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        page = 1
        job?.cancel()
        _state.value = JavMostListUiState(isLoading = true)
        job = viewModelScope.launch {
            fetch(newSource, 1)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = JavMostListUiState(error = e.message ?: e.javaClass.simpleName)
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

    private fun applyFirst(result: JavMostListPage) {
        _state.value = JavMostListUiState(
            items = result.items,
            hasNext = result.hasNext && result.items.isNotEmpty(),
        )
    }

    private suspend fun fetch(src: JavMostSource, page: Int): Result<JavMostListPage> = when (src) {
        is JavMostSource.Listing -> JavMostRepo.listing(src.type, src.group, page)
        is JavMostSource.Search -> JavMostRepo.search(src.query, page)
    }
}
