package com.yenaly.han1meviewer.SitesHub.Balbums.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFileKind
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsMedia
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsRepo
import com.yenaly.han1meviewer.SitesHub.Balbums.data.repository.BalbumsHistoryRepo
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.ignoreErrors
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BalbumsFileUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val code: String = "",
    val media: BalbumsMedia? = null,
)

@HiltViewModel
class BalbumsFileViewModel @Inject constructor(
    private val balbumsHistoryRepo: BalbumsHistoryRepo,
    private val balbumsRepo: Lazy<BalbumsRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(BalbumsFileUiState())
    val state: StateFlow<BalbumsFileUiState> = _state.asStateFlow()

    private val _player = MutableStateFlow(SitePlayerState())
    val playerState: StateFlow<SitePlayerState> = _player.asStateFlow()

    private var code: String = ""
    private var job: Job? = null

    fun load(fileCode: String, force: Boolean = false) {
        if (!force && code == fileCode && _state.value.media != null) return
        code = fileCode
        job?.cancel()
        _player.value = SitePlayerState()
        _state.value = BalbumsFileUiState(code = fileCode)
        job = viewModelScope.launch {
            balbumsRepo.get().media(fileCode)
                .onSuccess { media ->
                    _state.value = BalbumsFileUiState(isLoading = false, code = fileCode, media = media)
                    if (media.kind == BalbumsFileKind.VIDEO || media.kind == BalbumsFileKind.AUDIO) {
                        _player.update {
                            it.copy(
                                url = media.url, quality = "", qualityOptions = emptyMap(),
                                isReady = true, isPlaying = false, position = 0L, duration = 0L,
                            )
                        }
                    }
                    ignoreErrors {
                        balbumsHistoryRepo.recordVisit(fileCode, media.name, media.posterUrl.orEmpty(), 1)
                    }
                }
                .onFailure { e ->
                    _state.value = BalbumsFileUiState(
                        isLoading = false,
                        code = fileCode,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }

    fun retry() = load(code, force = true)

    fun setSpeed(speed: Float) = _player.update { it.copy(speed = speed) }
    fun setPlaying(playing: Boolean) = _player.update { it.copy(isPlaying = playing) }
    fun setPosition(position: Long, duration: Long) = _player.update {
        it.copy(position = position, duration = if (duration > 0) duration else it.duration)
    }
    fun setFullscreen(fullscreen: Boolean) = _player.update { it.copy(isFullscreen = fullscreen) }
}
