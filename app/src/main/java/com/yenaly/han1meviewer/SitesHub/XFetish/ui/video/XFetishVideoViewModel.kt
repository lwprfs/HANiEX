package com.yenaly.han1meviewer.SitesHub.XFetish.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishDetail
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishSource
import com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishRepo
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

typealias XFetishPlayerState = SitePlayerState

sealed interface XFetishDetailState {
    data object Loading : XFetishDetailState
    data class Success(val detail: XFetishDetail) : XFetishDetailState
    data class Error(val message: String) : XFetishDetailState
}

sealed interface XFetishStreamState {
    data object Idle : XFetishStreamState
    data class Failed(val reason: String) : XFetishStreamState
    data object Success : XFetishStreamState
}

@HiltViewModel
class XFetishVideoViewModel @Inject constructor(
    private val xfetishRepo: Lazy<XFetishRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "XFetishVideoVM"
    }

    private val _detailState = MutableStateFlow<XFetishDetailState>(XFetishDetailState.Loading)
    val detailState: StateFlow<XFetishDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(XFetishPlayerState())
    val playerState: StateFlow<XFetishPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<XFetishStreamState>(XFetishStreamState.Idle)
    val streamState: StateFlow<XFetishStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private val _streamNonce = MutableStateFlow(0)
    /** Bumped when the stream link was refreshed, so the player rebuilds even for an equal URL. */
    val streamNonce: StateFlow<Int> = _streamNonce.asStateFlow()

    private var autoRefreshes = 0

    private var currentSources: List<XFetishSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is XFetishDetailState.Success) return
        currentCode = code
        autoRefreshes = 0
        loadJob?.cancel()
        _detailState.value = XFetishDetailState.Loading
        _streamState.value = XFetishStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            xfetishRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = XFetishDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        XFetishDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<XFetishSource>): XFetishSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: XFetishDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                XFetishStreamState.Failed(applicationContext.getString(R.string.xfetish_err_no_link))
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
        _streamState.value = XFetishStreamState.Success
    }

    fun retry() = load(currentCode, force = true)

    /**
     * The stream link carries a short-lived, IP-bound token and the matching cookies are issued
     * with the page. On a bad HTTP status, fetch the page once more for a fresh pair and rebuild
     * the player at the same position. Done at most once per loaded video.
     */
    fun refreshStreamOnce(): Boolean {
        if (autoRefreshes >= 1 || currentCode.isBlank()) return false
        autoRefreshes++
        val quality = _playerState.value.quality
        viewModelScope.launch {
            xfetishRepo.get().detail(currentCode)
                .onSuccess { detail ->
                    val chosen = detail.sources.firstOrNull { it.label == quality } ?: pick(detail.sources)
                    if (chosen == null) return@onSuccess
                    currentSources = detail.sources
                    _referer.value = chosen.referer
                    _playerState.update {
                        it.copy(
                            url = chosen.url,
                            quality = chosen.label,
                            qualityOptions = detail.sources.associate { s -> s.label to s.url },
                        )
                    }
                    _streamNonce.value = _streamNonce.value + 1
                }
                .onFailure { Log.e(TAG, "stream refresh failed", it) }
        }
        return true
    }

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
