package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeDetail
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeSource
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeRepo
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

typealias CosplayPornTubePlayerState = SitePlayerState

sealed interface CosplayPornTubeDetailState {
    data object Loading : CosplayPornTubeDetailState
    data class Success(val detail: CosplayPornTubeDetail) : CosplayPornTubeDetailState
    data class Error(val message: String) : CosplayPornTubeDetailState
}

sealed interface CosplayPornTubeStreamState {
    data object Idle : CosplayPornTubeStreamState
    data class Failed(val reason: String) : CosplayPornTubeStreamState
    data object Success : CosplayPornTubeStreamState
}

@HiltViewModel
class CosplayPornTubeVideoViewModel @Inject constructor(
    private val cosplayPornTubeRepo: Lazy<CosplayPornTubeRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "CosplayPornTubeVideoVM"
    }

    private val _detailState = MutableStateFlow<CosplayPornTubeDetailState>(CosplayPornTubeDetailState.Loading)
    val detailState: StateFlow<CosplayPornTubeDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(CosplayPornTubePlayerState())
    val playerState: StateFlow<CosplayPornTubePlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<CosplayPornTubeStreamState>(CosplayPornTubeStreamState.Idle)
    val streamState: StateFlow<CosplayPornTubeStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<CosplayPornTubeSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is CosplayPornTubeDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = CosplayPornTubeDetailState.Loading
        _streamState.value = CosplayPornTubeStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            cosplayPornTubeRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = CosplayPornTubeDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        CosplayPornTubeDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<CosplayPornTubeSource>): CosplayPornTubeSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: CosplayPornTubeDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                CosplayPornTubeStreamState.Failed(applicationContext.getString(R.string.cosplayporntube_err_no_link))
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
        _streamState.value = CosplayPornTubeStreamState.Success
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
