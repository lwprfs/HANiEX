package com.yenaly.han1meviewer.SitesHub.JavDock.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockListPage
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface JavDockListSource {

    data class Path(val path: String) : JavDockListSource
    data class Search(val query: String) : JavDockListSource
}

data class JavDockListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class JavDockListViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(JavDockListUiState())
    val state: StateFlow<JavDockListUiState> = _state.asStateFlow()

    private var source: JavDockListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: JavDockListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = JavDockListUiState(isLoading = true)
        job = viewModelScope.launch {
            JavDockRepo.videos(firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = JavDockListUiState(error = e.message ?: e.javaClass.simpleName)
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
            JavDockRepo.videos(url)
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

    private fun applyFirst(result: JavDockListPage) {
        nextUrl = result.nextUrl
        _state.value = JavDockListUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: JavDockListSource): String = when (src) {
        is JavDockListSource.Path -> JavDockConstants.absUrl(src.path)
        is JavDockListSource.Search -> JavDockConstants.searchUrl(src.query)
    }
}
