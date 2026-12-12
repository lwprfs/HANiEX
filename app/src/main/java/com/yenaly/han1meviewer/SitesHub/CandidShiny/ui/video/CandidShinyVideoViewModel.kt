package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyDetail
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinySource
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote.CandidShinyRepo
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

typealias CandidShinyPlayerState = SitePlayerState

sealed interface CandidShinyDetailState {
    data object Loading : CandidShinyDetailState
    data class Success(val detail: CandidShinyDetail) : CandidShinyDetailState
    data class Error(val message: String) : CandidShinyDetailState
}

sealed interface CandidShinyStreamState {
    data object Idle : CandidShinyStreamState
    data class Failed(val reason: String) : CandidShinyStreamState
    data object Success : CandidShinyStreamState
}

@HiltViewModel
class CandidShinyVideoViewModel @Inject constructor(
    private val candidShinyRepo: Lazy<CandidShinyRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "CandidShinyVideoVM"
    }

    private val _detailState = MutableStateFlow<CandidShinyDetailState>(CandidShinyDetailState.Loading)
    val detailState: StateFlow<CandidShinyDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(CandidShinyPlayerState())
    val playerState: StateFlow<CandidShinyPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<CandidShinyStreamState>(CandidShinyStreamState.Idle)
    val streamState: StateFlow<CandidShinyStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<CandidShinySource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is CandidShinyDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = CandidShinyDetailState.Loading
        _streamState.value = CandidShinyStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            candidShinyRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = CandidShinyDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        CandidShinyDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<CandidShinySource>): CandidShinySource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: CandidShinyDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value = CandidShinyStreamState.Failed(
                detail.streamError.ifBlank { applicationContext.getString(R.string.candidshiny_err_no_link) }
            )
            return
        }
        currentSources = detail.sources
        _referer.value = chosen.referer
        _playerState.update {
            it.copy(
                url = chosen.url,
                quality = chosen.label,
                qualityOptions = detail.sources.associate { s -> s.label to s.url },
                isReady = true,
            )
        }
        _streamState.value = CandidShinyStreamState.Success
    }

    fun retry() = load(currentCode, force = true)

    /** Called when the player itself fails, e.g. the video host answers 502 for the stream. */
    fun reportPlaybackError(host: String, httpCode: Int, detail: String) {
        val ctx = applicationContext
        val message = when {
            httpCode in 500..599 -> ctx.getString(R.string.candidshiny_err_host_down, host, httpCode)
            httpCode == 401 || httpCode == 403 || httpCode == 429 ->
                ctx.getString(R.string.candidshiny_err_host_blocked, host, httpCode)
            httpCode > 0 -> ctx.getString(R.string.candidshiny_err_host_http, host, httpCode)
            else -> ctx.getString(R.string.candidshiny_err_playback, host, detail)
        }
        _playerState.update { it.copy(isPlaying = false) }
        _streamState.value = CandidShinyStreamState.Failed(message)
    }

    fun setQuality(quality: String) {
        val url = _playerState.value.qualityOptions[quality] ?: return
        currentSources.firstOrNull { it.label == quality }?.let { _referer.value = it.referer }
        _streamState.value = CandidShinyStreamState.Success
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
    }
}
