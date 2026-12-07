package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.video

import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.R
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruSettings
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComment
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComments
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruDetail
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruServer
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruStreamResolver
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

typealias JavGuruPlayerState = SitePlayerState

sealed interface JavGuruDetailState {
    data object Loading : JavGuruDetailState
    data class Success(val detail: JavGuruDetail) : JavGuruDetailState
    data class Error(val message: String) : JavGuruDetailState
}

sealed interface JavGuruStreamState {
    data object Idle : JavGuruStreamState
    data object Loading : JavGuruStreamState
    data class Failed(val reason: String) : JavGuruStreamState
    data object Success : JavGuruStreamState
}

data class JavGuruCommentsState(
    val comments: JavGuruComments = JavGuruComments(),
    val posting: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class JavGuruVideoViewModel @Inject constructor(
    private val javGuruRepo: Lazy<JavGuruRepo>,
    private val javGuruStreamResolver: Lazy<JavGuruStreamResolver>,
) : ViewModel() {

    private companion object {
        const val TAG = "JavGuruVideoVM"
    }

    private val _detailState = MutableStateFlow<JavGuruDetailState>(JavGuruDetailState.Loading)
    val detailState: StateFlow<JavGuruDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(JavGuruPlayerState())
    val playerState: StateFlow<JavGuruPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<JavGuruStreamState>(JavGuruStreamState.Idle)
    val streamState: StateFlow<JavGuruStreamState> = _streamState.asStateFlow()

    private val _comments = MutableStateFlow(JavGuruCommentsState())
    val comments: StateFlow<JavGuruCommentsState> = _comments.asStateFlow()

    private val _selectedServer = MutableStateFlow(-1)
    val selectedServer: StateFlow<Int> = _selectedServer.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentCode: String = ""
    private var loadJob: Job? = null
    private var streamJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is JavGuruDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        streamJob?.cancel()
        _detailState.value = JavGuruDetailState.Loading
        _comments.value = JavGuruCommentsState()
        _streamState.value = JavGuruStreamState.Idle
        _selectedServer.value = -1
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            javGuruRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = JavGuruDetailState.Success(detail)
                    _comments.value = JavGuruCommentsState(comments = detail.comments)
                    resolveAuto(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        JavGuruDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun orderedIndices(detail: JavGuruDetail): List<Int> = detail.servers.indices.toList()

    private fun resolveAuto(detail: JavGuruDetail) {
        val order = orderedIndices(detail)
        if (order.isEmpty()) {
            _streamState.value =
                JavGuruStreamState.Failed(applicationContext.getString(R.string.javguru_err_no_server))
            return
        }
        resolveFrom(detail, if (JavGuruSettings.autoFallback) order else order.take(1))
    }

    fun selectServer(index: Int) {
        val detail = (_detailState.value as? JavGuruDetailState.Success)?.detail ?: return
        if (index !in detail.servers.indices) return
        _selectedServer.value = index
        resolveFrom(detail, listOf(index))
    }

    fun retry() {
        val detail = (_detailState.value as? JavGuruDetailState.Success)?.detail ?: return
        val index = _selectedServer.value
        if (index in detail.servers.indices) {
            val order = if (JavGuruSettings.autoFallback) {
                listOf(index) + orderedIndices(detail).filter { it != index }
            } else listOf(index)
            resolveFrom(detail, order)
        } else {
            resolveAuto(detail)
        }
    }

    private fun resolveFrom(detail: JavGuruDetail, order: List<Int>) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            _streamState.value = JavGuruStreamState.Loading
            _playerState.update { it.copy(url = "", isReady = false) }
            for (i in order) {
                val server = detail.servers[i]
                _selectedServer.value = i
                val streams = runCatching { javGuruStreamResolver.get().resolve(detail, server) }
                    .onFailure { Log.e(TAG, "resolve ${server.name} failed", it) }
                    .getOrDefault(emptyList())
                val stream = streams.firstOrNull() ?: continue
                _referer.value = stream.referer
                com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork.get()
                    .rememberStreamReferer(currentCode, stream.referer)
                _playerState.update {
                    it.copy(
                        url = stream.url,
                        quality = stream.label,
                        qualityOptions = streams.associate { s -> s.label to s.url },
                        isReady = true,
                    )
                }
                _streamState.value = JavGuruStreamState.Success
                return@launch
            }
            val reason = javGuruStreamResolver.get().lastError
            _streamState.value = JavGuruStreamState.Failed(
                applicationContext.getString(R.string.javguru_err_no_link) +
                    if (reason.isNotBlank()) "\n$reason" else ""
            )
        }
    }

    fun postComment(name: String, email: String, text: String, parent: JavGuruComment?) {
        val code = currentCode
        if (code.isBlank() || _comments.value.posting) return
        val before = _comments.value.comments
        viewModelScope.launch {
            _comments.update { it.copy(posting = true) }
            javGuruRepo.get().postComment(code, name, email, text, parent, before.nonceName)
                .onSuccess {
                    JavGuruSettings.commentName = name
                    JavGuruSettings.commentEmail = email
                    val refreshed = javGuruRepo.get().comments(code).getOrNull()
                    val appeared = refreshed != null && refreshed.items.size > before.items.size
                    _comments.update { state ->
                        state.copy(
                            comments = refreshed ?: state.comments,
                            posting = false,
                            message = applicationContext.getString(
                                if (appeared) R.string.xh_comment_posted
                                else R.string.javguru_comment_pending
                            ),
                        )
                    }
                }
                .onFailure { e ->
                    Log.e(TAG, "post comment failed", e)
                    _comments.update { state ->
                        state.copy(
                            posting = false,
                            message = applicationContext.getString(R.string.javguru_comment_post_failed) +
                                e.message?.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty(),
                        )
                    }
                }
        }
    }

    fun consumeCommentMessage() = _comments.update { it.copy(message = null) }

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
