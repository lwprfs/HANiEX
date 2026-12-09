package com.yenaly.han1meviewer.SitesHub.XFetish.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishListPage
import com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishRepo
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

sealed interface XFetishListSource {

    data class Path(val path: String) : XFetishListSource
    data class Search(val query: String) : XFetishListSource
}

data class XFetishListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class XFetishListViewModel @Inject constructor(
    private val xfetishRepo: Lazy<XFetishRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(XFetishListUiState())
    val state: StateFlow<XFetishListUiState> = _state.asStateFlow()

    private var source: XFetishListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: XFetishListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = XFetishListUiState(isLoading = true)
        job = viewModelScope.launch {
            xfetishRepo.get().videos(firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = XFetishListUiState(error = e.message ?: e.javaClass.simpleName)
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
            xfetishRepo.get().videos(url)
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

    private fun applyFirst(result: XFetishListPage) {
        nextUrl = result.nextUrl
        _state.value = XFetishListUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: XFetishListSource): String = when (src) {
        is XFetishListSource.Path -> XFetishConstants.absUrl(src.path)
        is XFetishListSource.Search ->
            XFetishConstants.searchUrl(src.query, XFetishConstants.SearchType.VIDEOS)
    }
}
