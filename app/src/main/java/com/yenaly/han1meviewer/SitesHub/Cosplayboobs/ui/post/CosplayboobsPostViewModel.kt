package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.post

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsSettings
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsDetail
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsStream
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsRepo
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsStreamResolver
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.repository.CosplayboobsHistoryRepo
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

typealias CosplayboobsPlayerState = SitePlayerState

sealed interface CosplayboobsDetailState {
    data object Loading : CosplayboobsDetailState
    data class Success(val detail: CosplayboobsDetail) : CosplayboobsDetailState
    data class Error(val message: String) : CosplayboobsDetailState
}

sealed interface CosplayboobsStreamState {
    data object Idle : CosplayboobsStreamState
    data object Loading : CosplayboobsStreamState
    data class Failed(val reason: String) : CosplayboobsStreamState
    data object Success : CosplayboobsStreamState
}

@HiltViewModel
class CosplayboobsPostViewModel @Inject constructor(
    private val cosplayboobsHistoryRepo: CosplayboobsHistoryRepo,
    private val cosplayboobsNetwork: Lazy<CosplayboobsNetwork>,
    private val cosplayboobsRepo: Lazy<CosplayboobsRepo>,
    private val cosplayboobsStreamResolver: Lazy<CosplayboobsStreamResolver>,
) : ViewModel() {

    private companion object {
        const val TAG = "CosplayboobsPostVM"
    }

    private val _detailState = MutableStateFlow<CosplayboobsDetailState>(CosplayboobsDetailState.Loading)
    val detailState: StateFlow<CosplayboobsDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(CosplayboobsPlayerState())
    val playerState: StateFlow<CosplayboobsPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<CosplayboobsStreamState>(CosplayboobsStreamState.Idle)
    val streamState: StateFlow<CosplayboobsStreamState> = _streamState.asStateFlow()

    private val _selectedVideo = MutableStateFlow(0)
    val selectedVideo: StateFlow<Int> = _selectedVideo.asStateFlow()

    private val _referer = MutableStateFlow(CosplayboobsConstants.STREAM_REFERER)
    val referer: StateFlow<String> = _referer.asStateFlow()
    private val _origin = MutableStateFlow(CosplayboobsConstants.STREAM_ORIGIN)
    val origin: StateFlow<String> = _origin.asStateFlow()

    private var currentSlug = ""
    private var loadJob: Job? = null
    private var streamJob: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && currentSlug == slug && _detailState.value is CosplayboobsDetailState.Success) return
        currentSlug = slug
        loadJob?.cancel()
        streamJob?.cancel()
        _detailState.value = CosplayboobsDetailState.Loading
        _streamState.value = CosplayboobsStreamState.Idle
        _selectedVideo.value = 0
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            cosplayboobsRepo.get().detail(slug)
                .onSuccess { detail ->
                    _detailState.value = CosplayboobsDetailState.Success(detail)
                    ignoreErrors {
                        cosplayboobsHistoryRepo.touch(slug, detail.title, detail.coverUrl)
                    }
                    if (detail.hasVideo) resolve(detail, 0)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value = CosplayboobsDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    fun selectVideo(index: Int) {
        val detail = (_detailState.value as? CosplayboobsDetailState.Success)?.detail ?: return
        if (index !in detail.videos.indices) return
        resolve(detail, index)
    }

    fun retry() {
        val detail = (_detailState.value as? CosplayboobsDetailState.Success)?.detail ?: return
        resolve(detail, _selectedVideo.value.coerceIn(0, (detail.videos.size - 1).coerceAtLeast(0)))
    }

    private fun resolve(detail: CosplayboobsDetail, index: Int) {
        val ref = detail.videos.getOrNull(index) ?: return
        streamJob?.cancel()
        _selectedVideo.value = index
        streamJob = viewModelScope.launch {
            _streamState.value = CosplayboobsStreamState.Loading
            _playerState.update { it.copy(url = "", isReady = false) }
            val streams: List<CosplayboobsStream> =
                runCatching { cosplayboobsStreamResolver.get().resolve(ref, detail.pageUrl) }
                    .onFailure { Log.e(TAG, "resolve failed", it) }
                    .getOrDefault(emptyList())
            val stream = cosplayboobsStreamResolver.get().choose(streams, CosplayboobsSettings.preferredQuality)
            if (stream == null) {
                _streamState.value = CosplayboobsStreamState.Failed(ref.url)
                return@launch
            }
            _referer.value = stream.referer
            _origin.value = stream.origin
            cosplayboobsNetwork.get().rememberStreamReferer(currentSlug, stream.referer)
            _playerState.update {
                it.copy(
                    url = stream.url,
                    quality = stream.label,
                    qualityOptions = streams.associate { s -> s.label to s.url },
                    isReady = true,
                )
            }
            _streamState.value = CosplayboobsStreamState.Success
        }
    }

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
