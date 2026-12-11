package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsDetail
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsSource
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsRepo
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

typealias CamCapsPlayerState = SitePlayerState

sealed interface CamCapsDetailState {
    data object Loading : CamCapsDetailState
    data class Success(val detail: CamCapsDetail) : CamCapsDetailState
    data class Error(val message: String) : CamCapsDetailState
}

sealed interface CamCapsStreamState {
    data object Idle : CamCapsStreamState
    data class Failed(val reason: String) : CamCapsStreamState
    data object Success : CamCapsStreamState
}

@HiltViewModel
class CamCapsVideoViewModel @Inject constructor(
    private val camCapsRepo: Lazy<CamCapsRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "CamCapsVideoVM"
    }

    private val _detailState = MutableStateFlow<CamCapsDetailState>(CamCapsDetailState.Loading)
    val detailState: StateFlow<CamCapsDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(CamCapsPlayerState())
    val playerState: StateFlow<CamCapsPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<CamCapsStreamState>(CamCapsStreamState.Idle)
    val streamState: StateFlow<CamCapsStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<CamCapsSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is CamCapsDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = CamCapsDetailState.Loading
        _streamState.value = CamCapsStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            camCapsRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = CamCapsDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        CamCapsDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<CamCapsSource>): CamCapsSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: CamCapsDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                CamCapsStreamState.Failed(applicationContext.getString(R.string.camcaps_err_no_link))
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
        _streamState.value = CamCapsStreamState.Success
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
    }
}
