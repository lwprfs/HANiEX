package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlLink
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlPhoto
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote.BlinkgirlRepo
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.repository.BlinkgirlHistoryRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.yenaly.han1meviewer.util.ignoreErrors

data class BlinkgirlAlbumUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val code: String = "",
    val title: String = "",
    val pageUrl: String = "",
    val coverUrl: String = "",
    val photoCount: Int? = null,
    val photos: List<BlinkgirlPhoto> = emptyList(),
    val categories: List<BlinkgirlLink> = emptyList(),
    val related: List<HanimeInfo> = emptyList(),
)

@HiltViewModel
class BlinkgirlAlbumViewModel @Inject constructor(
    private val blinkgirlHistoryRepo: BlinkgirlHistoryRepo,
) : ViewModel() {

    private val _state = MutableStateFlow(BlinkgirlAlbumUiState())
    val state: StateFlow<BlinkgirlAlbumUiState> = _state.asStateFlow()

    private var code: String = ""
    private var job: Job? = null

    fun load(albumCode: String, force: Boolean = false, recordHistory: Boolean = true) {
        if (!force && code == albumCode && _state.value.photos.isNotEmpty()) return
        code = albumCode
        job?.cancel()
        _state.value = BlinkgirlAlbumUiState(code = albumCode)
        job = viewModelScope.launch {
            BlinkgirlRepo.album(albumCode)
                .onSuccess { page ->
                    _state.value = BlinkgirlAlbumUiState(
                        isLoading = false,
                        code = albumCode,
                        title = page.title,
                        pageUrl = page.pageUrl,
                        coverUrl = page.coverUrl,
                        photoCount = page.photoCount ?: page.photos.size,
                        photos = page.photos,
                        categories = page.categories,
                        related = page.related,
                    )
                    if (recordHistory) {
                        ignoreErrors {
                            blinkgirlHistoryRepo.recordVisit(albumCode, page.title, page.coverUrl, 1)
                        }
                    }
                }
                .onFailure { e ->
                    _state.value = BlinkgirlAlbumUiState(
                        code = albumCode,
                        isLoading = false,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }

    fun retry() = load(code, force = true)
}
