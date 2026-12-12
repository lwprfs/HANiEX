package com.yenaly.han1meviewer.SitesHub.AzNude.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeDetail
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeSource
import com.yenaly.han1meviewer.SitesHub.AzNude.data.remote.AzNudeRepo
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

typealias AzNudePlayerState = SitePlayerState

sealed interface AzNudeDetailState {
    data object Loading : AzNudeDetailState
    data class Success(val detail: AzNudeDetail) : AzNudeDetailState
    data class Error(val message: String) : AzNudeDetailState
}

sealed interface AzNudeStreamState {
    data object Idle : AzNudeStreamState
    data class Failed(val reason: String) : AzNudeStreamState
    data object Success : AzNudeStreamState
}

@HiltViewModel
class AzNudeVideoViewModel @Inject constructor(
    private val azNudeRepo: Lazy<AzNudeRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "AzNudeVideoVM"
    }

    private val _detailState = MutableStateFlow<AzNudeDetailState>(AzNudeDetailState.Loading)
    val detailState: StateFlow<AzNudeDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(AzNudePlayerState())
    val playerState: StateFlow<AzNudePlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<AzNudeStreamState>(AzNudeStreamState.Idle)
    val streamState: StateFlow<AzNudeStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<AzNudeSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is AzNudeDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = AzNudeDetailState.Loading
        _streamState.value = AzNudeStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            azNudeRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = AzNudeDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        AzNudeDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<AzNudeSource>): AzNudeSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: AzNudeDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                AzNudeStreamState.Failed(applicationContext.getString(R.string.aznude_err_no_link))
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
        _streamState.value = AzNudeStreamState.Success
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
