package com.yenaly.han1meviewer.SitesHub.JavMost.ui.video

import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.R
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostSettings
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostDetail
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostServer
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostRepo
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostStreamResolver
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

typealias JavMostPlayerState = SitePlayerState

sealed interface JavMostDetailState {
    data object Loading : JavMostDetailState
    data class Success(val detail: JavMostDetail) : JavMostDetailState
    data class Error(val message: String) : JavMostDetailState
}

sealed interface JavMostStreamState {
    data object Idle : JavMostStreamState
    data object Loading : JavMostStreamState
    data class Failed(val reason: String) : JavMostStreamState
    data object Success : JavMostStreamState
}

@HiltViewModel
class JavMostVideoViewModel @Inject constructor(
    private val javMostStreamResolver: Lazy<JavMostStreamResolver>,
) : ViewModel() {

    private companion object {
        const val TAG = "JavMostVideoVM"
    }

    private val _detailState = MutableStateFlow<JavMostDetailState>(JavMostDetailState.Loading)
    val detailState: StateFlow<JavMostDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(JavMostPlayerState())
    val playerState: StateFlow<JavMostPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<JavMostStreamState>(JavMostStreamState.Idle)
    val streamState: StateFlow<JavMostStreamState> = _streamState.asStateFlow()

    private val _selectedServer = MutableStateFlow(-1)
    val selectedServer: StateFlow<Int> = _selectedServer.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentCode: String = ""
    private var loadJob: Job? = null
    private var streamJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is JavMostDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        streamJob?.cancel()
        _detailState.value = JavMostDetailState.Loading
        _streamState.value = JavMostStreamState.Idle
        _selectedServer.value = -1
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            JavMostRepo.detail(code)
                .onSuccess { detail ->
                    _detailState.value = JavMostDetailState.Success(detail)
                    resolveAuto(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        JavMostDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun orderedIndices(detail: JavMostDetail): List<Int> = detail.servers.indices.toList()

    private fun resolveAuto(detail: JavMostDetail) {
        val order = orderedIndices(detail)
        if (order.isEmpty()) {
            _streamState.value =
                JavMostStreamState.Failed(applicationContext.getString(R.string.javmost_err_no_server))
            return
        }
        resolveFrom(detail, if (JavMostSettings.autoFallback) order else order.take(1))
    }

    fun selectServer(index: Int) {
        val detail = (_detailState.value as? JavMostDetailState.Success)?.detail ?: return
        if (index !in detail.servers.indices) return
        _selectedServer.value = index
        resolveFrom(detail, listOf(index))
    }

    fun retry() {
        val detail = (_detailState.value as? JavMostDetailState.Success)?.detail ?: return
        val index = _selectedServer.value
        if (index in detail.servers.indices) {
            val order = if (JavMostSettings.autoFallback) {
                listOf(index) + orderedIndices(detail).filter { it != index }
            } else listOf(index)
            resolveFrom(detail, order)
        } else {
            resolveAuto(detail)
        }
    }

    private fun resolveFrom(detail: JavMostDetail, order: List<Int>) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            _streamState.value = JavMostStreamState.Loading
            _playerState.update { it.copy(url = "", isReady = false) }
            for (i in order) {
                val server = detail.servers[i]
                _selectedServer.value = i
                val streams = runCatching { javMostStreamResolver.get().resolve(detail, server) }
                    .onFailure { Log.e(TAG, "resolve ${server.name} failed", it) }
                    .getOrDefault(emptyList())
                val stream = streams.firstOrNull() ?: continue
                _referer.value = stream.referer
                com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork.get()
                    .rememberStreamReferer(currentCode, stream.referer)
                _playerState.update {
                    it.copy(
                        url = stream.url,
                        quality = stream.label,
                        qualityOptions = streams.associate { s -> s.label to s.url },
                        isReady = true,
                    )
                }
                _streamState.value = JavMostStreamState.Success
                return@launch
            }
            _streamState.value =
                JavMostStreamState.Failed(applicationContext.getString(R.string.javmost_err_no_link))
        }
    }

    fun setQuality(quality: String) {
        val url = _playerState.value.qualityOptions[quality] ?: return
        _playerState.update { it.copy(quality = quality, url = url) }
    }

    fun setSpeed(speed: Float) = _playerState.update { it.copy(speed = speed) }

    fun setPlaying(playing: Boolean) = _playerState.update { it.copy(isPlaying = playing) }

    fun setPosition(position: Long, duration: Long) = _playerState.update {
        it.copy(position = position, duration = if (duration > 0) duration else it.duration)
    }

    fun setFullscreen(fullscreen: Boolean) = _playerState.update { it.copy(isFullscreen = fullscreen) }

    override fun onCleared() {
        super.onCleared()
        loadJob?.cancel()
        streamJob?.cancel()
    }
}
