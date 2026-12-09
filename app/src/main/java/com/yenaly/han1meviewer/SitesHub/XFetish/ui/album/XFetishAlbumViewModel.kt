package com.yenaly.han1meviewer.SitesHub.XFetish.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishAlbum
import com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishRepo
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface XFetishAlbumState {
    data object Loading : XFetishAlbumState
    data class Success(val album: XFetishAlbum) : XFetishAlbumState
    data class Error(val message: String) : XFetishAlbumState
}

@HiltViewModel
class XFetishAlbumViewModel @Inject constructor(
    private val xfetishRepo: Lazy<XFetishRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow<XFetishAlbumState>(XFetishAlbumState.Loading)
    val state: StateFlow<XFetishAlbumState> = _state.asStateFlow()

    private var code = ""
    private var job: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && this.code == code && _state.value is XFetishAlbumState.Success) return
        this.code = code
        job?.cancel()
        _state.value = XFetishAlbumState.Loading
        job = viewModelScope.launch {
            xfetishRepo.get().album(code)
                .onSuccess { _state.value = XFetishAlbumState.Success(it) }
                .onFailure {
                    _state.value = XFetishAlbumState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    fun retry() = load(code, force = true)
}
