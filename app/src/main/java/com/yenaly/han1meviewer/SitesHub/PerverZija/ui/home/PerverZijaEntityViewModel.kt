package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaEntity
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

data class PerverZijaEntityUiState(
    val items: List<PerverZijaEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PerverZijaEntityViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(PerverZijaEntityUiState())
    val state: StateFlow<PerverZijaEntityUiState> = _state.asStateFlow()

    private var kind: PerverZijaConstants.EntityKind? = null
    private var page = 1
    private var job: Job? = null

    fun setSource(newKind: PerverZijaConstants.EntityKind, force: Boolean = false) {
        if (!force && newKind == kind && _state.value.items.isNotEmpty()) return
        kind = newKind
        page = 1
        job?.cancel()
        _state.value = PerverZijaEntityUiState(isLoading = true)
        job = viewModelScope.launch {
            PerverZijaRepo.entities(newKind, 1)
                .onSuccess {
                    _state.value = PerverZijaEntityUiState(
                        items = it.items,
                        hasNext = it.hasNext && it.items.isNotEmpty(),
                    )
                }
                .onFailure { e ->
                    _state.value = PerverZijaEntityUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        kind?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val k = kind ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            val next = page + 1
            PerverZijaRepo.entities(k, next)
                .onSuccess { result ->
                    page = next
                    _state.update { old ->
                        old.copy(
                            items = (old.items + result.items).distinctBy { it.path },
                            isLoadingMore = false,
                            hasNext = result.hasNext && result.items.isNotEmpty(),
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }
}
