package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsCard
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsModelInfo
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class StrawberryFieldsListUiState(
    val cards: List<StrawberryFieldsCard> = emptyList(),
    val model: StrawberryFieldsModelInfo? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class StrawberryFieldsListViewModel @Inject constructor(
    private val strawberryFieldsRepo: Lazy<StrawberryFieldsRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(StrawberryFieldsListUiState())
    val state: StateFlow<StrawberryFieldsListUiState> = _state.asStateFlow()

    private var path: String? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newPath: String, force: Boolean = false) {
        if (!force && newPath == path && _state.value.cards.isNotEmpty()) return
        path = newPath
        nextUrl = null
        job?.cancel()

        val keptModel = _state.value.model.takeIf { newPath.startsWith("model.php") }
        _state.value = StrawberryFieldsListUiState(model = keptModel, isLoading = true)
        job = viewModelScope.launch {
            strawberryFieldsRepo.get().page(StrawberryFieldsConstants.pageUrl(newPath))
                .onSuccess { result ->
                    nextUrl = result.nextUrl
                    _state.value = StrawberryFieldsListUiState(
                        cards = result.cards,
                        model = result.model,
                        hasNext = result.hasNext && result.cards.isNotEmpty(),
                    )
                }
                .onFailure { e ->
                    _state.value = StrawberryFieldsListUiState(
                        model = keptModel,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }

    fun refresh() {
        path?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val url = nextUrl ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            strawberryFieldsRepo.get().page(url)
                .onSuccess { result ->
                    nextUrl = result.nextUrl
                    _state.update { old ->
                        val merged = (old.cards + result.cards).distinctBy { it.slug }
                        old.copy(
                            cards = merged,
                            isLoadingMore = false,
                            hasNext = result.hasNext && merged.size > old.cards.size,
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false, hasNext = false) } }
        }
    }
}
