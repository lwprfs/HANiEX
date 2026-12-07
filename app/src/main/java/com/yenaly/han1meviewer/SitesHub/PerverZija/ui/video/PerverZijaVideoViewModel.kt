package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaDetail
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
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

typealias PerverZijaPlayerState = SitePlayerState

sealed interface PerverZijaDetailState {
    data object Loading : PerverZijaDetailState
    data class Success(val detail: PerverZijaDetail) : PerverZijaDetailState
    data class Error(val message: String) : PerverZijaDetailState
}

sealed interface PerverZijaStreamState {
    data object Idle : PerverZijaStreamState
    data object Loading : PerverZijaStreamState
    data class Failed(val reason: String) : PerverZijaStreamState
    data object Success : PerverZijaStreamState
}

@HiltViewModel
class PerverZijaVideoViewModel @Inject constructor(
    private val perverZijaNetwork: Lazy<PerverZijaNetwork>,
) : ViewModel() {

    private companion object {
        const val TAG = "PerverZijaVideoVM"
    }

    private val _detailState = MutableStateFlow<PerverZijaDetailState>(PerverZijaDetailState.Loading)
    val detailState: StateFlow<PerverZijaDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(PerverZijaPlayerState())
    val playerState: StateFlow<PerverZijaPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<PerverZijaStreamState>(PerverZijaStreamState.Idle)
    val streamState: StateFlow<PerverZijaStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    data class RefreshedStream(val label: String, val url: String, val options: Map<String, String>)

    private var recoverAttempts = 0
    private var currentCode: String = ""
    private var loadJob: Job? = null
    private var streamJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is PerverZijaDetailState.Success) return
        currentCode = code
        recoverAttempts = 0
        loadJob?.cancel()
        streamJob?.cancel()
        _detailState.value = PerverZijaDetailState.Loading
        _streamState.value = PerverZijaStreamState.Idle
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            PerverZijaRepo.detail(code)
                .onSuccess { detail ->
                    _detailState.value = PerverZijaDetailState.Success(detail)
                    resolveStreams(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        PerverZijaDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private suspend fun resolveStreamList(detail: PerverZijaDetail): List<PerverZijaStream> =
        runCatching { PerverZijaRepo.streams(detail) }
            .onFailure { Log.e(TAG, "stream resolve failed", it) }
            .getOrDefault(emptyList())

    private fun resolveStreams(detail: PerverZijaDetail) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            _streamState.value = PerverZijaStreamState.Loading
            val streams = resolveStreamList(detail)
            val chosen = streams.firstOrNull()
            if (chosen == null) {
                _streamState.value = PerverZijaStreamState.Failed(
                    applicationContext.getString(R.string.perverzija_err_no_link)
                )
                return@launch
            }
            _referer.value = chosen.referer
            perverZijaNetwork.get().rememberStreamReferer(currentCode, chosen.referer)
            _playerState.update {
                it.copy(
                    url = chosen.url,
                    quality = chosen.label,
                    qualityOptions = streams.associate { s -> s.label to s.url },
                    isReady = true,
                )
            }
            _streamState.value = PerverZijaStreamState.Success
        }
    }

    suspend fun refreshStream(): RefreshedStream? {
        if (recoverAttempts >= 3 || currentCode.isBlank()) return null
        recoverAttempts++
        val detail = PerverZijaRepo.detail(currentCode).getOrNull() ?: return null
        val streams = resolveStreamList(detail)
        val label = _playerState.value.quality
        val src = streams.firstOrNull { it.label == label } ?: streams.firstOrNull() ?: return null
        return RefreshedStream(src.label, src.url, streams.associate { it.label to it.url })
    }

    fun commitRefreshed(r: RefreshedStream) = _playerState.update {
        it.copy(url = r.url, quality = r.label, qualityOptions = r.options)
    }

    fun retry() = load(currentCode, force = true)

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
