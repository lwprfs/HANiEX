package com.yenaly.han1meviewer.SitesHub.JavDock.ui.entities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockEntity
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockEntityPage
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

data class JavDockEntitySource(
    val kind: JavDockConstants.EntityKind,
)

data class JavDockEntityUiState(
    val items: List<JavDockEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class JavDockEntityViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(JavDockEntityUiState())
    val state: StateFlow<JavDockEntityUiState> = _state.asStateFlow()

    private var source: JavDockEntitySource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: JavDockEntitySource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = JavDockEntityUiState(isLoading = true)
        job = viewModelScope.launch {
            JavDockRepo.entities(firstUrl(newSource), newSource.kind)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = JavDockEntityUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val url = nextUrl ?: return
        val kind = source?.kind ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            JavDockRepo.entities(url, kind)
                .onSuccess { result ->
                    nextUrl = result.nextUrl?.takeIf { it != url }
                    _state.update { old ->
                        old.copy(
                            items = (old.items + result.items).distinctBy { it.path },
                            isLoadingMore = false,
                            hasNext = nextUrl != null && result.items.isNotEmpty(),
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: JavDockEntityPage) {
        nextUrl = result.nextUrl
        _state.value = JavDockEntityUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: JavDockEntitySource): String =
        JavDockConstants.absUrl(src.kind.listPath)
}
