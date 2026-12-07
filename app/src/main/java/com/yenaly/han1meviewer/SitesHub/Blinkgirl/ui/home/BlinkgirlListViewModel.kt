package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlListPage
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote.BlinkgirlRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface BlinkgirlSource {
    data class Category(val path: String) : BlinkgirlSource
    data class Search(val query: String) : BlinkgirlSource

    data class Url(val url: String) : BlinkgirlSource

    fun firstUrl(): String = when (this) {
        is Category -> BlinkgirlConstants.categoryUrl(path)
        is Search -> BlinkgirlConstants.searchUrl(query)
        is Url -> url
    }
}

data class BlinkgirlListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val heading: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextUrl: String? = null,
    val error: String? = null,
) {
    val hasNext: Boolean get() = nextUrl != null
}

@HiltViewModel
class BlinkgirlListViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(BlinkgirlListUiState())
    val state: StateFlow<BlinkgirlListUiState> = _state.asStateFlow()

    private var source: BlinkgirlSource? = null
    private var job: Job? = null

    fun setSource(newSource: BlinkgirlSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        job?.cancel()
        _state.value = BlinkgirlListUiState(isLoading = true)
        job = viewModelScope.launch {
            BlinkgirlRepo.list(newSource.firstUrl())
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = BlinkgirlListUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val next = current.nextUrl ?: return
        if (current.isLoading || current.isLoadingMore) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            BlinkgirlRepo.list(next)
                .onSuccess { result ->
                    _state.update { old ->
                        val merged = (old.items + result.items).distinctBy { it.videoCode }

                        val progressed = merged.size > old.items.size
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            nextUrl = result.nextUrl.takeIf { progressed && it != next },
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: BlinkgirlListPage) {
        _state.value = BlinkgirlListUiState(
            items = result.items,
            heading = result.heading,
            nextUrl = result.nextUrl.takeIf { result.items.isNotEmpty() },
        )
    }
}
