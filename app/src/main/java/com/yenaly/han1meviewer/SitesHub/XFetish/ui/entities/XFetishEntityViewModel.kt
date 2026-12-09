package com.yenaly.han1meviewer.SitesHub.XFetish.ui.entities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishEntity
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishEntityPage
import com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class XFetishEntitySource(
    val kind: XFetishConstants.EntityKind,
    val query: String? = null,
)

data class XFetishEntityUiState(
    val items: List<XFetishEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class XFetishEntityViewModel @Inject constructor(
    private val xfetishRepo: Lazy<XFetishRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(XFetishEntityUiState())
    val state: StateFlow<XFetishEntityUiState> = _state.asStateFlow()

    private var source: XFetishEntitySource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: XFetishEntitySource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = XFetishEntityUiState(isLoading = true)
        job = viewModelScope.launch {
            xfetishRepo.get().entities(firstUrl(newSource), newSource.kind)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = XFetishEntityUiState(error = e.message ?: e.javaClass.simpleName)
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
            xfetishRepo.get().entities(url, kind)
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

    private fun applyFirst(result: XFetishEntityPage) {
        nextUrl = result.nextUrl
        _state.value = XFetishEntityUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: XFetishEntitySource): String =
        XFetishConstants.absUrl(src.kind.listPath)
}
