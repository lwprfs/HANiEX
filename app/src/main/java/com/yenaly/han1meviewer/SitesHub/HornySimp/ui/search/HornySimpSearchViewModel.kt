package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSuggestion
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HornySimpSuggestUiState(
    /** The text the suggestions below belong to. */
    val forQuery: String = "",
    val items: List<HornySimpSuggestion> = emptyList(),
    val isLoading: Boolean = false,
)

/**
 * Drives the two search "previews": the dropdown while typing, and the models/tags strip
 * shown above the results of a submitted search.
 */
class HornySimpSearchViewModel : ViewModel() {

    private val _typing = MutableStateFlow(HornySimpSuggestUiState())
    val typing: StateFlow<HornySimpSuggestUiState> = _typing.asStateFlow()

    private val _related = MutableStateFlow(HornySimpSuggestUiState())
    val related: StateFlow<HornySimpSuggestUiState> = _related.asStateFlow()

    private var typingJob: Job? = null
    private var relatedJob: Job? = null

    fun onQueryChanged(text: String) {
        val q = text.trim()
        typingJob?.cancel()
        if (q.length < HornySimpConstants.SUGGEST_MIN_CHARS) {
            _typing.value = HornySimpSuggestUiState(forQuery = q)
            return
        }
        _typing.value = _typing.value.copy(forQuery = q, isLoading = true)
        typingJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            val items = HornySimpRepo.suggest(q).getOrDefault(emptyList())
            _typing.value = HornySimpSuggestUiState(forQuery = q, items = items)
        }
    }

    fun clearTyping() {
        typingJob?.cancel()
        _typing.value = HornySimpSuggestUiState()
    }

    fun loadRelated(query: String) {
        val q = query.trim()
        if (q == _related.value.forQuery && !_related.value.isLoading) return
        relatedJob?.cancel()
        if (q.length < HornySimpConstants.SUGGEST_MIN_CHARS) {
            _related.value = HornySimpSuggestUiState(forQuery = q)
            return
        }
        _related.value = HornySimpSuggestUiState(forQuery = q, isLoading = true)
        relatedJob = viewModelScope.launch {
            val items = HornySimpRepo.suggest(q).getOrDefault(emptyList())
            _related.value = HornySimpSuggestUiState(forQuery = q, items = items)
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 250L
    }
}
