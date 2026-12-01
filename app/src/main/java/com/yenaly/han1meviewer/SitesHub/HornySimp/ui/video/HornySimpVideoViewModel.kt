package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpDetail
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSource
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

typealias HornySimpPlayerState = SitePlayerState

sealed interface HornySimpDetailState {
    data object Loading : HornySimpDetailState
    data class Success(val detail: HornySimpDetail) : HornySimpDetailState
    data class Error(val message: String) : HornySimpDetailState
}

sealed interface HornySimpStreamState {
    data object Idle : HornySimpStreamState
    data class Failed(val reason: String) : HornySimpStreamState
    data object Success : HornySimpStreamState
}

class HornySimpVideoViewModel : ViewModel() {

    private companion object {
        const val TAG = "HornySimpVideoVM"
    }

    private val _detailState = MutableStateFlow<HornySimpDetailState>(HornySimpDetailState.Loading)
    val detailState: StateFlow<HornySimpDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(HornySimpPlayerState())
    val playerState: StateFlow<HornySimpPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<HornySimpStreamState>(HornySimpStreamState.Idle)
    val streamState: StateFlow<HornySimpStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<HornySimpSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is HornySimpDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = HornySimpDetailState.Loading
        _streamState.value = HornySimpStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            HornySimpRepo.detail(code)
                .onSuccess { detail ->
                    _detailState.value = HornySimpDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        HornySimpDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun serverOf(source: HornySimpSource): Int =
        source.label.removePrefix("Server ").takeWhile { it.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE

    private fun pick(sources: List<HornySimpSource>): HornySimpSource? {
        val firstServer = sources.minOfOrNull(::serverOf) ?: return null
        val pool = sources.filter { serverOf(it) == firstServer }
        return pool.maxByOrNull { it.height } ?: pool.firstOrNull()
    }

    private fun applySources(detail: HornySimpDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                HornySimpStreamState.Failed(applicationContext.getString(R.string.hornysimp_err_no_link))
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
        _streamState.value = HornySimpStreamState.Success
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
