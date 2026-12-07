package com.yenaly.han1meviewer.SitesHub.OnAir.ui.chat

import androidx.lifecycle.ViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.OnAirChatMessage
import com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirChatRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class OnAirChatUiState(
    val messages: List<OnAirChatMessage> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isSending: Boolean = false,
    val sendError: String? = null,
    val loadError: String? = null,
    val hasCsrfToken: Boolean = false,
    val lastUpdatedAt: Long = 0L,
)

@HiltViewModel
class OnAirChatViewModel @Inject constructor(
    @ApplicationContext private val application: Context,
    private val onAirChatRepo: Lazy<OnAirChatRepo>,
) : ViewModel() {

    companion object {
        private const val TAG = "OnAirChatViewModel"
    }

    private val _uiState = MutableStateFlow(OnAirChatUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var sendJob: Job? = null

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = initial || it.messages.isEmpty(),
                    isRefreshing = !initial && it.messages.isNotEmpty(),
                    loadError = null,
                )
            }
            val result = onAirChatRepo.get().fetchChatPage(1)
            result.onSuccess { page ->
                _uiState.update {
                    it.copy(
                        messages = page.messages,
                        isLoading = false,
                        isRefreshing = false,
                        hasCsrfToken = page.csrfToken.isNotBlank(),
                        loadError = page.formError,
                        lastUpdatedAt = System.currentTimeMillis(),
                    )
                }
            }.onFailure { e ->
                Log.e(TAG, "refresh failed", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        loadError = e.message ?: applicationContext.getString(R.string.onair_failed_to_load_chat),
                    )
                }
            }
        }
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        if (_uiState.value.isSending) return
        sendJob?.cancel()
        sendJob = viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, sendError = null) }
            when (val result = onAirChatRepo.get().postChatMessage(trimmed)) {
                is OnAirChatRepo.ChatPostResult.Success -> {
                    _uiState.update { it.copy(isSending = false, sendError = null) }
                    refresh(initial = false)
                }
                is OnAirChatRepo.ChatPostResult.FormError -> {
                    _uiState.update { it.copy(isSending = false, sendError = result.message) }
                }
                is OnAirChatRepo.ChatPostResult.LoginRequired -> {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            sendError = applicationContext.getString(R.string.onair_your_session_expired_sign_in_again),
                        )
                    }
                }
                is OnAirChatRepo.ChatPostResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            sendError = result.throwable.message ?: applicationContext.getString(R.string.onair_network_error),
                        )
                    }
                }
            }
        }
    }

    fun clearSendError() {
        _uiState.update { it.copy(sendError = null) }
    }

    override fun onCleared() {
        super.onCleared()
        loadJob?.cancel()
        sendJob?.cancel()
    }
}
