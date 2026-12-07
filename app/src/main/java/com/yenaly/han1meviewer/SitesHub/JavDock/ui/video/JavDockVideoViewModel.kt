package com.yenaly.han1meviewer.SitesHub.JavDock.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockDetail
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockStream
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockRepo
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockStreamResolver
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

typealias JavDockPlayerState = SitePlayerState

sealed interface JavDockDetailState {
    data object Loading : JavDockDetailState
    data class Success(val detail: JavDockDetail) : JavDockDetailState
    data class Error(val message: String) : JavDockDetailState
}

sealed interface JavDockStreamState {
    data object Idle : JavDockStreamState
    data object Loading : JavDockStreamState
    data class Failed(val reason: String) : JavDockStreamState
    data object Success : JavDockStreamState
}

@HiltViewModel
class JavDockVideoViewModel @Inject constructor(
    private val javDockNetwork: Lazy<JavDockNetwork>,
    private val javDockStreamResolver: Lazy<JavDockStreamResolver>,
) : ViewModel() {

    private companion object {
        const val TAG = "JavDockVideoVM"
    }

    private val _detailState = MutableStateFlow<JavDockDetailState>(JavDockDetailState.Loading)
    val detailState: StateFlow<JavDockDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(JavDockPlayerState())
    val playerState: StateFlow<JavDockPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<JavDockStreamState>(JavDockStreamState.Idle)
    val streamState: StateFlow<JavDockStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<JavDockStream> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null
    private var streamJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is JavDockDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        streamJob?.cancel()
        _detailState.value = JavDockDetailState.Loading
        _streamState.value = JavDockStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            JavDockRepo.detail(code)
                .onSuccess { detail ->
                    _detailState.value = JavDockDetailState.Success(detail)
                    resolveStreams(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        JavDockDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun resolveStreams(detail: JavDockDetail) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            _streamState.value = JavDockStreamState.Loading
            val urls = javDockStreamResolver.get().playerUrls(detail)
            if (urls.isEmpty()) {
                _streamState.value =
                    JavDockStreamState.Failed(applicationContext.getString(R.string.javdock_err_no_link))
                return@launch
            }
            for (playerUrl in urls) {
                val streams = runCatching { javDockStreamResolver.get().resolve(detail, playerUrl) }
                    .onFailure { Log.e(TAG, "resolve failed: $playerUrl", it) }
                    .getOrDefault(emptyList())
                val chosen = streams.firstOrNull() ?: continue
                applyStreams(streams, chosen)
                return@launch
            }
            _streamState.value =
                JavDockStreamState.Failed(applicationContext.getString(R.string.javdock_err_no_link))
        }
    }

    private fun applyStreams(streams: List<JavDockStream>, chosen: JavDockStream) {
        currentSources = streams
        _referer.value = chosen.referer
        javDockNetwork.get().rememberStreamReferer(currentCode, chosen.referer)
        _playerState.update {
            it.copy(
                url = chosen.url,
                quality = chosen.label,
                qualityOptions = streams.associate { s -> s.label to s.url },
                isReady = true,
            )
        }
        _streamState.value = JavDockStreamState.Success
    }

    fun retry() = load(currentCode, force = true)

    fun setQuality(quality: String) {
        val url = _playerState.value.qualityOptions[quality] ?: return
        currentSources.firstOrNull { it.label == quality }?.let { _referer.value = it.referer }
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
