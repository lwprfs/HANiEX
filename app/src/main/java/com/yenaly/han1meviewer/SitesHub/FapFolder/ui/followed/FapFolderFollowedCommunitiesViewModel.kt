package com.yenaly.han1meviewer.SitesHub.FapFolder.ui.followed

import androidx.lifecycle.ViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderSessionCache
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.model.FapFolderGroupRow
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetworkRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class FapFolderFollowedCommunitiesUiState(
    val username: String = "",
    val userId: Long? = null,
    val items: List<FapFolderGroupRow> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val sessionExpired: Boolean = false,
    val currentOffset: Int = 1,
)

@HiltViewModel
class FapFolderFollowedCommunitiesViewModel @Inject constructor(
    @ApplicationContext private val application: Context,
    private val fapFolderNetworkRepo: Lazy<FapFolderNetworkRepo>,
    private val fapFolderSessionCache: Lazy<FapFolderSessionCache>,
) : ViewModel() {

    companion object {
        private const val TAG = "FapFollowedCommVM"
        private const val MAX_PAGES = 100
    }

    private val _uiState = MutableStateFlow(FapFolderFollowedCommunitiesUiState())
    val uiState = _uiState.asStateFlow()

    private var headerJob: Job? = null
    private var moreJob: Job? = null

    private val seenKeys = mutableSetOf<String>()

    fun load() {
        if (_uiState.value.items.isNotEmpty() && _uiState.value.userId != null) return

        headerJob?.cancel()
        moreJob?.cancel()
        seenKeys.clear()

        _uiState.update {
            it.copy(
                items = emptyList(),
                isLoading = true,
                isLoadingMore = false,
                hasMore = false,
                errorMessage = null,
                sessionExpired = false,
                currentOffset = 1,
            )
        }

        val cachedUsername = fapFolderSessionCache.get().viewerUsername()
        if (cachedUsername.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = applicationContext.getString(R.string.fap_not_signed_in_sign_in_to),
                    sessionExpired = true,
                )
            }
            return
        }

        headerJob = viewModelScope.launch {
            fapFolderNetworkRepo.get().getFollowedCommunitiesFirstPage(cachedUsername)
                .collect { state ->
                    when (state) {
                        is VideoLoadingState.Loading -> Unit
                        is VideoLoadingState.Success -> {
                            val page = state.info
                            val fresh = page.groups.filter {
                                seenKeys.add(keyOf(it))
                            }
                            _uiState.update {
                                it.copy(
                                    username = page.username ?: cachedUsername,
                                    userId = page.userId,
                                    items = fresh,
                                    isLoading = false,
                                    hasMore = page.hasMore && fresh.isNotEmpty(),
                                    currentOffset = 1,
                                    errorMessage = null,
                                    sessionExpired = false,
                                )
                            }
                        }
                        is VideoLoadingState.NoContent -> _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = applicationContext.getString(R.string.fap_profile_not_found),
                            )
                        }
                        is VideoLoadingState.Error -> {
                            val msg = state.throwable.message
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = msg ?: applicationContext.getString(R.string.fap_failed_to_load),
                                    sessionExpired =
                                        msg?.contains("session", true) == true,
                                )
                            }
                        }
                    }
                }
        }
    }

    fun refresh() {
        _uiState.update { it.copy(items = emptyList(), userId = null) }
        load()
    }

    fun loadMore() = loadMoreInternal(forceAfterError = false)

    private fun loadMoreInternal(forceAfterError: Boolean) {
        val state = _uiState.value

        val canRetryAfterError = forceAfterError && state.errorMessage != null
        if (state.isLoading || state.isLoadingMore || (!state.hasMore && !canRetryAfterError)) return
        val uid = state.userId ?: return
        if (state.currentOffset >= MAX_PAGES) {
            _uiState.update { it.copy(hasMore = false) }
            return
        }

        moreJob?.cancel()
        moreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }

            fapFolderNetworkRepo.get().loadMoreFollowedCommunities(uid, state.currentOffset)
                .collect { page ->
                    when (page) {
                        is PageLoadingState.Loading -> Unit
                        is PageLoadingState.Success -> {
                            val fresh = page.info.filter { seenKeys.add(keyOf(it)) }
                            _uiState.update {
                                it.copy(
                                    items = it.items + fresh,
                                    isLoadingMore = false,
                                    hasMore = page.info.isNotEmpty() && fresh.isNotEmpty(),
                                    currentOffset = it.currentOffset + 1,
                                    errorMessage = null,
                                )
                            }
                        }
                        is PageLoadingState.NoMoreData -> _uiState.update {
                            it.copy(isLoadingMore = false, hasMore = false)
                        }
                        is PageLoadingState.Error -> {
                            val msg = page.throwable.message
                            _uiState.update {
                                it.copy(
                                    isLoadingMore = false,
                                    errorMessage = msg,
                                    hasMore = false,
                                    sessionExpired =
                                        msg?.contains("session", true) == true,
                                )
                            }
                        }
                    }
                }
        }
    }

    fun retry() {
        if (_uiState.value.items.isEmpty()) refresh() else loadMoreInternal(forceAfterError = true)
    }

    private fun keyOf(group: FapFolderGroupRow): String =
        group.groupId?.toString() ?: group.slug.lowercase()

    override fun onCleared() {
        super.onCleared()
        headerJob?.cancel()
        moreJob?.cancel()
        Log.d(TAG, "onCleared")
    }
}
