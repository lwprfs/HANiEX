package com.yenaly.han1meviewer.SitesHub.PornOne.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneDetail
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneSource
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneRepo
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

typealias PornOnePlayerState = SitePlayerState

sealed interface PornOneDetailState {
    data object Loading : PornOneDetailState
    data class Success(val detail: PornOneDetail) : PornOneDetailState
    data class Error(val message: String) : PornOneDetailState
}

sealed interface PornOneStreamState {
    data object Idle : PornOneStreamState
    data class Failed(val reason: String) : PornOneStreamState
    data object Success : PornOneStreamState
}

@HiltViewModel
class PornOneVideoViewModel @Inject constructor(
    private val pornOneRepo: Lazy<PornOneRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "PornOneVideoVM"
    }

    private val _detailState = MutableStateFlow<PornOneDetailState>(PornOneDetailState.Loading)
    val detailState: StateFlow<PornOneDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(PornOnePlayerState())
    val playerState: StateFlow<PornOnePlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<PornOneStreamState>(PornOneStreamState.Idle)
    val streamState: StateFlow<PornOneStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<PornOneSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is PornOneDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = PornOneDetailState.Loading
        _streamState.value = PornOneStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            pornOneRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = PornOneDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        PornOneDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<PornOneSource>): PornOneSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: PornOneDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                PornOneStreamState.Failed(applicationContext.getString(R.string.pornone_err_no_link))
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
        _streamState.value = PornOneStreamState.Success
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
