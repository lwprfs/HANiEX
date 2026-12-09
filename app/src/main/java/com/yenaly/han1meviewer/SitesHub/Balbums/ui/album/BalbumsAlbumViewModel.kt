package com.yenaly.han1meviewer.SitesHub.Balbums.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsAlbumPage
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFile
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsRepo
import com.yenaly.han1meviewer.SitesHub.Balbums.data.repository.BalbumsHistoryRepo
import com.yenaly.han1meviewer.util.ignoreErrors
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BalbumsAlbumUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val code: String = "",
    val title: String = "",
    val pageUrl: String = "",
    val coverUrl: String = "",
    val fileCount: Int? = null,
    val sizeText: String? = null,
    val loadedPages: Int = 0,
    val totalPages: Int = 1,
    val files: List<BalbumsFile> = emptyList(),
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
) {
    val hasMorePages: Boolean get() = loadedPages in 1 until totalPages
}

@HiltViewModel
class BalbumsAlbumViewModel @Inject constructor(
    private val balbumsHistoryRepo: BalbumsHistoryRepo,
    private val balbumsRepo: Lazy<BalbumsRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(BalbumsAlbumUiState())
    val state: StateFlow<BalbumsAlbumUiState> = _state.asStateFlow()

    private var code: String = ""
    private var job: Job? = null

    fun load(albumCode: String, force: Boolean = false) {
        if (!force && code == albumCode && _state.value.loadedPages > 0) return
        code = albumCode
        job?.cancel()
        _state.value = BalbumsAlbumUiState(code = albumCode)
        job = viewModelScope.launch {
            balbumsRepo.get().album(albumCode, 1)
                .onSuccess { page ->
                    apply(page, replace = true)
                    ignoreErrors {
                        balbumsHistoryRepo.recordVisit(albumCode, page.title, page.coverUrl, 1)
                    }
                }
                .onFailure { e ->
                    _state.value = BalbumsAlbumUiState(
                        code = albumCode,
                        isLoading = false,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }

    fun retry() = load(code, force = true)

    /** Next `?page=N` of the album; called when the grid scrolls near its end. */
    fun loadNextPage() {
        val s = _state.value
        if (s.isLoading || s.isLoadingMore || !s.hasMorePages) return
        _state.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        val next = s.loadedPages + 1
        job = viewModelScope.launch {
            var page: BalbumsAlbumPage? = null
            repeat(3) { attempt ->
                if (page == null) {
                    page = balbumsRepo.get().album(code, next).getOrNull()
                    if (page == null) delay(400L * (attempt + 1))
                }
            }
            val loaded = page
            if (loaded != null) apply(loaded, replace = false)
            else _state.update { it.copy(isLoadingMore = false, loadMoreFailed = true) }
        }
    }

    private fun apply(page: BalbumsAlbumPage, replace: Boolean) {
        _state.update { old ->
            old.copy(
                isLoading = false,
                error = null,
                title = if (replace || old.title.isBlank()) page.title else old.title,
                pageUrl = page.pageUrl,
                coverUrl = old.coverUrl.ifBlank { page.coverUrl },
                fileCount = page.fileCount ?: old.fileCount,
                sizeText = page.sizeText ?: old.sizeText,
                loadedPages = maxOf(old.loadedPages, page.page),
                totalPages = maxOf(old.totalPages, page.totalPages, page.page),
                files = if (replace) page.files else (old.files + page.files).distinctBy { it.slug },
                isLoadingMore = false,
                loadMoreFailed = false,
            )
        }
    }
}
