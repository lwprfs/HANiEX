package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlCategory
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote.BlinkgirlRepo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

data class BlinkgirlBrowseUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val categories: List<BlinkgirlCategory> = emptyList(),
)

@HiltViewModel
class BlinkgirlBrowseViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(BlinkgirlBrowseUiState())
    val state: StateFlow<BlinkgirlBrowseUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = BlinkgirlBrowseUiState(isLoading = true)
        viewModelScope.launch {
            BlinkgirlRepo.categories()
                .onSuccess { list ->
                    _state.value = if (list.isEmpty()) {
                        BlinkgirlBrowseUiState(isLoading = false, error = "No categories found")
                    } else {
                        BlinkgirlBrowseUiState(isLoading = false, categories = list)
                    }
                }
                .onFailure { e ->
                    _state.value = BlinkgirlBrowseUiState(
                        isLoading = false,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }
}
