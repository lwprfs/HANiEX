package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.entities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidEntity
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidEntityPage
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class ThotvidEntitySource(
    val kind: ThotvidConstants.EntityKind,
    val query: String? = null,
)

data class ThotvidEntityUiState(
    val items: List<ThotvidEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ThotvidEntityViewModel @Inject constructor(
    private val thotvidRepo: Lazy<ThotvidRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(ThotvidEntityUiState())
    val state: StateFlow<ThotvidEntityUiState> = _state.asStateFlow()

    private var source: ThotvidEntitySource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: ThotvidEntitySource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = ThotvidEntityUiState(isLoading = true)
        job = viewModelScope.launch {
            thotvidRepo.get().entities(firstUrl(newSource), newSource.kind)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = ThotvidEntityUiState(error = e.message ?: e.javaClass.simpleName)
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
            thotvidRepo.get().entities(url, kind)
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

    private fun applyFirst(result: ThotvidEntityPage) {
        nextUrl = result.nextUrl
        _state.value = ThotvidEntityUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: ThotvidEntitySource): String =
        ThotvidConstants.absUrl(src.kind.listPath)
}
