package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.post

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsDetail
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsNetwork
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsRepo
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsStreamResolver
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.repository.StrawberryFieldsHistoryRepo
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import kotlinx.coroutines.CancellationException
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

typealias StrawberryFieldsPlayerState = SitePlayerState

sealed interface StrawberryFieldsDetailState {
    data object Loading : StrawberryFieldsDetailState
    data class Success(val detail: StrawberryFieldsDetail) : StrawberryFieldsDetailState
    data class Error(val message: String) : StrawberryFieldsDetailState
}

sealed interface StrawberryFieldsStreamState {
    data object Idle : StrawberryFieldsStreamState
    data object Loading : StrawberryFieldsStreamState
    data class Failed(val reason: String) : StrawberryFieldsStreamState
    data object Success : StrawberryFieldsStreamState
}

@HiltViewModel
class StrawberryFieldsPostViewModel @Inject constructor(
    private val strawberryFieldsHistoryRepo: StrawberryFieldsHistoryRepo,
    private val strawberryFieldsNetwork: Lazy<StrawberryFieldsNetwork>,
    private val strawberryFieldsRepo: Lazy<StrawberryFieldsRepo>,
    private val strawberryFieldsStreamResolver: Lazy<StrawberryFieldsStreamResolver>,
) : ViewModel() {

    private companion object {
        const val TAG = "StrawberryFieldsPostVM"
    }

    private val _detailState = MutableStateFlow<StrawberryFieldsDetailState>(StrawberryFieldsDetailState.Loading)
    val detailState: StateFlow<StrawberryFieldsDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(StrawberryFieldsPlayerState())
    val playerState: StateFlow<StrawberryFieldsPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<StrawberryFieldsStreamState>(StrawberryFieldsStreamState.Idle)
    val streamState: StateFlow<StrawberryFieldsStreamState> = _streamState.asStateFlow()

    private val _selectedVideo = MutableStateFlow(0)
    val selectedVideo: StateFlow<Int> = _selectedVideo.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()
    private val _origin = MutableStateFlow("")
    val origin: StateFlow<String> = _origin.asStateFlow()

    private var currentSlug = ""
    private var loadJob: Job? = null
    private var streamJob: Job? = null

    fun load(slug: String, force: Boolean = false) {
        if (!force && currentSlug == slug && _detailState.value is StrawberryFieldsDetailState.Success) return
        currentSlug = slug
        loadJob?.cancel()
        streamJob?.cancel()
        _detailState.value = StrawberryFieldsDetailState.Loading
        _streamState.value = StrawberryFieldsStreamState.Idle
        _selectedVideo.value = 0
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            strawberryFieldsRepo.get().detail(slug)
                .onSuccess { detail ->
                    _detailState.value = StrawberryFieldsDetailState.Success(detail)
                    ignoreErrors {
                        strawberryFieldsHistoryRepo.touch(slug, detail.title, detail.coverUrl)
                    }
                    if (detail.hasVideo) resolve(detail, 0)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value = StrawberryFieldsDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    fun selectVideo(index: Int) {
        val detail = (_detailState.value as? StrawberryFieldsDetailState.Success)?.detail ?: return
        if (index !in detail.videos.indices) return
        resolve(detail, index, fallback = false)
    }

    fun selectPhotoMirror(mirrorId: String) {
        val detail = (_detailState.value as? StrawberryFieldsDetailState.Success)?.detail ?: return
        if (mirrorId == detail.mirrorId) return
        loadJob?.cancel()
        _detailState.value = StrawberryFieldsDetailState.Loading
        loadJob = viewModelScope.launch {
            strawberryFieldsRepo.get().detail(currentSlug, mirrorId)
                .onSuccess { _detailState.value = StrawberryFieldsDetailState.Success(it) }
                .onFailure {
                    GlobalToasts.show(
                        it.message ?: it.javaClass.simpleName, level = GlobalToasts.ToastLevel.ERROR,
                    )
                    _detailState.value = StrawberryFieldsDetailState.Success(detail)
                }
        }
    }

    fun retry() {
        val detail = (_detailState.value as? StrawberryFieldsDetailState.Success)?.detail ?: return
        resolve(detail, _selectedVideo.value.coerceIn(0, (detail.videos.size - 1).coerceAtLeast(0)))
    }

    private fun resolve(detail: StrawberryFieldsDetail, index: Int, fallback: Boolean = true) {
        if (index !in detail.videos.indices) return
        streamJob?.cancel()
        _selectedVideo.value = index
        streamJob = viewModelScope.launch {
            _streamState.value = StrawberryFieldsStreamState.Loading
            _playerState.update { it.copy(url = "", isReady = false) }
            val order = if (fallback) {
                listOf(index) + detail.videos.indices.filter { it != index }
            } else listOf(index)
            for (i in order) {
                val ref = detail.videos[i]
                _selectedVideo.value = i
                val stream = try {
                    val embed = ref.url.ifBlank { strawberryFieldsRepo.get().embedFor(detail, ref.mirrorId) }
                    strawberryFieldsStreamResolver.get().resolve(embed, detail.pageUrl)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "resolve failed for ${ref.label}", e)
                    null
                } ?: continue
                _referer.value = stream.referer
                _origin.value = stream.origin
                strawberryFieldsNetwork.get().rememberStreamReferer(currentSlug, stream.referer)
                _playerState.update {
                    it.copy(
                        url = stream.url,
                        quality = stream.label,
                        qualityOptions = mapOf(stream.label to stream.url),
                        isReady = true,
                    )
                }
                _streamState.value = StrawberryFieldsStreamState.Success
                return@launch
            }
            _streamState.value = StrawberryFieldsStreamState.Failed(detail.pageUrl)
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
