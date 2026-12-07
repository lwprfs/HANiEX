package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelCard
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class HornySimpModelsUiState(
    val items: List<HornySimpModelCard> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class HornySimpModelsViewModel @Inject constructor(
    private val hornySimpRepo: Lazy<HornySimpRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(HornySimpModelsUiState())
    val state: StateFlow<HornySimpModelsUiState> = _state.asStateFlow()

    private var letter = ""
    private var query = ""
    private var page = 1
    private var job: Job? = null
    private var started = false

    fun setFilter(newLetter: String, newQuery: String, force: Boolean = false) {
        if (!force && started && newLetter == letter && newQuery == query) return
        started = true
        letter = newLetter
        query = newQuery
        page = 1
        job?.cancel()
        _state.value = HornySimpModelsUiState(isLoading = true)
        job = viewModelScope.launch {
            hornySimpRepo.get().models(1, letter, query)
                .onSuccess {
                    _state.value = HornySimpModelsUiState(
                        items = it.items,
                        hasNext = it.hasNext && it.items.isNotEmpty(),
                    )
                }
                .onFailure {
                    _state.value = HornySimpModelsUiState(error = it.message ?: it.javaClass.simpleName)
                }
        }
    }

    fun refresh() = setFilter(letter, query, force = true)

    fun loadMore() {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            val next = page + 1
            hornySimpRepo.get().models(next, letter, query)
                .onSuccess { result ->
                    page = next
                    _state.update { old ->
                        val merged = (old.items + result.items).distinctBy { it.slug }
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            hasNext = result.hasNext && merged.size > old.items.size,
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }
}
