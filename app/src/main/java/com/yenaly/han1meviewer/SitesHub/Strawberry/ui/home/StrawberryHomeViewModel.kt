package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.home

import androidx.lifecycle.ViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryProfileCache
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryPageInfo
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryUserProfile
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoCard
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetworkRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

@HiltViewModel
class StrawberryHomeViewModel @Inject constructor(
    @ApplicationContext private val application: Context,
    private val strawberryNetworkRepo: Lazy<StrawberryNetworkRepo>,
    private val strawberryProfileCache: Lazy<StrawberryProfileCache>,
) : ViewModel() {

    companion object {
        private const val TAG = "StrawberryHomeViewModel"
        private const val CACHE_TTL_MS = 5 * 60 * 1000L
    }

    private val _homeState = MutableStateFlow<WebsiteState<StrawberryHomeUiData>>(WebsiteState.Loading)
    val homeState = _homeState.asStateFlow()

    private val _cards = MutableStateFlow<List<StrawberryVideoCard>>(emptyList())
    val cards = _cards.asStateFlow()

    private val _pageInfo = MutableStateFlow<StrawberryPageInfo?>(null)
    val pageInfo = _pageInfo.asStateFlow()

    private val _loadedPage = MutableStateFlow(1)
    val loadedPage = _loadedPage.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private val _pageStarts = MutableStateFlow<List<StrawberryPageStart>>(listOf(StrawberryPageStart(1, 0)))
    val pageStarts = _pageStarts.asStateFlow()

    private val _startPage = MutableStateFlow(1)
    val startPage = _startPage.asStateFlow()

    private val _currentUser = MutableStateFlow<StrawberryUserProfile?>(null)
    val currentUser = _currentUser.asStateFlow()

    private var lastFetchAt = 0L
    private var currentPage = 1
    private var hasMore = true

    private var currentQuery: String? = null
    private var currentField: String? = null
    private var currentLength: String? = null
    private var currentDate: String? = null
    private var currentSort: String? = null

    private var profileJob: Job? = null
    private var homeJob: Job? = null
    private var moreJob: Job? = null

    fun loadHomePage(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastFetchAt < CACHE_TTL_MS &&
            _homeState.value is WebsiteState.Success
        ) return
        launchLoad(_startPage.value)
    }

    private fun launchLoad(page: Int) {
        homeJob?.cancel()
        moreJob?.cancel()
        _isLoadingMore.value = false
        homeJob = viewModelScope.launch {
            strawberryNetworkRepo.get().getHomePage(
                page = page,
                query = currentQuery,
                field = currentField,
                length = currentLength,
                date = currentDate,
                sort = currentSort,
            ).collect { state ->
                if (!isActive) return@collect
                when (state) {
                    is WebsiteState.Loading -> {
                        if (_cards.value.isEmpty()) _homeState.value = WebsiteState.Loading
                    }

                    is WebsiteState.Success -> {
                        val info = state.info
                        if (page > 1 && info.videos.isEmpty()) {

                            _startPage.value = 1
                            _homeState.value = WebsiteState.Error(
                                IllegalStateException(
                                    application
                                        .getString(R.string.strawberry_page_empty, page)
                                )
                            )
                            return@collect
                        }
                        lastFetchAt = System.currentTimeMillis()
                        currentPage = page
                        hasMore = true
                        _loadedPage.value = page
                        _pageStarts.value = listOf(StrawberryPageStart(page, 0))
                        _cards.value = info.videos
                        _pageInfo.value = info.pageInfo
                        if (info.pageInfo == null) {
                            hasMore = info.videos.isNotEmpty()
                        }

                        info.currentUsername?.let { name ->
                            strawberryProfileCache.get().setCurrentUsername(name)
                            val cached = strawberryProfileCache.get().get(name)
                            if (cached != null) {
                                _currentUser.value = cached
                            } else {
                                refreshCurrentUser()
                            }
                        }

                        _homeState.value = WebsiteState.Success(
                            StrawberryHomeUiData(
                                videos = info.videos,
                                totalVideos = info.totalVideos,
                                totalPictures = info.totalPictures,
                                totalMembers = info.totalMembers,
                                announcementTitle = info.announcement?.title,
                                announcementUrl = info.announcement?.url,
                                categories = info.categories,
                                hiddenLockedCount = info.hiddenLockedCount,
                            )
                        )
                    }

                    is WebsiteState.Error -> {
                        Log.e(TAG, "Home load failed", state.throwable)
                        _homeState.value = WebsiteState.Error(state.throwable)
                    }
                }
            }
        }
    }

    fun jumpToPage(page: Int): Boolean {
        val total = _pageInfo.value?.total
        if (page < 1 || (total != null && page > total)) return false
        _startPage.value = page
        lastFetchAt = 0L
        _cards.value = emptyList()
        _pageStarts.value = listOf(StrawberryPageStart(page, 0))
        _loadedPage.value = page
        currentPage = page
        hasMore = true
        _homeState.value = WebsiteState.Loading
        launchLoad(page)
        return true
    }

    fun refresh() {
        lastFetchAt = 0L
        strawberryProfileCache.get().invalidate()
        _currentUser.value = null
        loadHomePage(force = true)
    }

    fun loadNextPage() {
        if (_isLoadingMore.value || !hasMore) return
        if (currentPage >= (_pageInfo.value?.total ?: Int.MAX_VALUE)) {
            hasMore = false
            return
        }
        val nextPage = currentPage + 1

        moreJob = viewModelScope.launch {
            _isLoadingMore.value = true
            strawberryNetworkRepo.get().getHomePagePaged(
                page = nextPage,
                query = currentQuery,
                field = currentField,
                length = currentLength,
                date = currentDate,
                sort = currentSort,
            ).collect { state ->
                if (!isActive) return@collect
                when (state) {
                    is PageLoadingState.Success -> {
                        val pair = state.info
                        val newCards = pair.first
                        val prevSize = _cards.value.size
                        if (newCards.isNotEmpty()) {
                            _pageStarts.update { it + StrawberryPageStart(nextPage, prevSize) }
                        }
                        _cards.update { prev ->
                            (prev + newCards).distinctBy { it.videoId }
                        }
                        pair.second?.let { _pageInfo.value = it }
                        currentPage = nextPage
                        _loadedPage.value = nextPage
                        _isLoadingMore.value = false
                        if (newCards.isEmpty()) hasMore = false
                        _homeState.update { s ->
                            if (s is WebsiteState.Success) {
                                s.copy(info = s.info.copy(videos = _cards.value))
                            } else s
                        }
                    }

                    is PageLoadingState.NoMoreData -> {
                        _isLoadingMore.value = false
                        hasMore = false
                    }

                    is PageLoadingState.Error -> {
                        _isLoadingMore.value = false
                    }

                    is PageLoadingState.Loading -> Unit
                }
            }
        }
    }

    fun applyHomeFilters(
        query: String? = null,
        field: String? = null,
        length: String? = null,
        date: String? = null,
        sort: String? = null,
    ) {
        currentQuery = query
        currentField = field
        currentLength = length
        currentDate = date
        currentSort = sort
        currentPage = 1
        hasMore = true
        lastFetchAt = 0L
        _startPage.value = 1
        _cards.value = emptyList()
        _pageInfo.value = null
        _loadedPage.value = 1
        _pageStarts.value = listOf(StrawberryPageStart(1, 0))
        loadHomePage(force = true)
    }

    fun currentUsername(): String? =
        _currentUser.value?.username ?: strawberryProfileCache.get().getCurrentUsername()

    fun refreshCurrentUser(force: Boolean = false) {
        val name = strawberryProfileCache.get().getCurrentUsername() ?: return
        if (!force) {
            val cached = strawberryProfileCache.get().get(name)
            if (cached != null) {
                _currentUser.value = cached
                return
            }
        }
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            strawberryNetworkRepo.get().getUserProfile(name).collect { state ->
                when (state) {
                    is VideoLoadingState.Success -> {
                        val profile = state.info
                        _currentUser.value = profile
                        strawberryProfileCache.get().put(name, profile)
                    }

                    is VideoLoadingState.Error -> {
                        Log.w(TAG, "refreshCurrentUser failed", state.throwable)
                    }

                    else -> Unit
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        profileJob?.cancel()
        homeJob?.cancel()
        moreJob?.cancel()
    }
}

data class StrawberryHomeUiData(
    val videos: List<StrawberryVideoCard>,
    val totalVideos: Int?,
    val totalPictures: Int?,
    val totalMembers: Int?,
    val announcementTitle: String?,
    val announcementUrl: String?,
    val categories: List<com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryCategory> = emptyList(),
    val hiddenLockedCount: Int = 0,
)
