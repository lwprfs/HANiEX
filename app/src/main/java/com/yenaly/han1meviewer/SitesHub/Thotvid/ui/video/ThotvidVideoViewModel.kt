package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidDetail
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidSource
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidRepo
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

typealias ThotvidPlayerState = SitePlayerState

sealed interface ThotvidDetailState {
    data object Loading : ThotvidDetailState
    data class Success(val detail: ThotvidDetail) : ThotvidDetailState
    data class Error(val message: String) : ThotvidDetailState
}

sealed interface ThotvidStreamState {
    data object Idle : ThotvidStreamState
    data class Failed(val reason: String) : ThotvidStreamState
    data object Success : ThotvidStreamState
}

@HiltViewModel
class ThotvidVideoViewModel @Inject constructor(
    private val thotvidRepo: Lazy<ThotvidRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "ThotvidVideoVM"
    }

    private val _detailState = MutableStateFlow<ThotvidDetailState>(ThotvidDetailState.Loading)
    val detailState: StateFlow<ThotvidDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(ThotvidPlayerState())
    val playerState: StateFlow<ThotvidPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<ThotvidStreamState>(ThotvidStreamState.Idle)
    val streamState: StateFlow<ThotvidStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<ThotvidSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is ThotvidDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = ThotvidDetailState.Loading
        _streamState.value = ThotvidStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            thotvidRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = ThotvidDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        ThotvidDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<ThotvidSource>): ThotvidSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: ThotvidDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                ThotvidStreamState.Failed(applicationContext.getString(R.string.thotvid_err_no_link))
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
        _streamState.value = ThotvidStreamState.Success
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
