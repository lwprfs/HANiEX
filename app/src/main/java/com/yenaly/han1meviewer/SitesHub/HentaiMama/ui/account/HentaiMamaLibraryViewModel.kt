package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountEpisode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountInfo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountPage
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLibraryTab
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaNotSignedInException
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.SeriesCard
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAccountRepo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class HentaiMamaListState<T>(
    val items: List<T> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = false,
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
)

data class HentaiMamaLibraryUiState(
    val account: HentaiMamaAccountInfo? = null,
    val series: HentaiMamaListState<SeriesCard> = HentaiMamaListState(),
    val episodes: HentaiMamaListState<HentaiMamaAccountEpisode> = HentaiMamaListState(),
    val history: HentaiMamaListState<HentaiMamaAccountEpisode> = HentaiMamaListState(),
    val sort: String = SORT_RECENT,
    val historyPaused: Boolean = false,
    val message: String? = null,
    val sessionExpired: Boolean = false,
)

const val SORT_RECENT = "recent"
const val SORT_AZ = "az"
const val SORT_VIEWS = "views"

@HiltViewModel
class HentaiMamaLibraryViewModel @Inject constructor(
    private val hentaiMamaAccountRepo: Lazy<HentaiMamaAccountRepo>,
    private val hentaiMamaAuth: Lazy<HentaiMamaAuth>,
) : ViewModel() {

    private val _state = MutableStateFlow(HentaiMamaLibraryUiState())
    val state: StateFlow<HentaiMamaLibraryUiState> = _state.asStateFlow()

    fun loadAccount(force: Boolean = false) {
        viewModelScope.launch {
            hentaiMamaAccountRepo.get().getAccount(force)
                .onSuccess { info -> _state.update { it.copy(account = info, sessionExpired = false) } }
                .onFailure { handleFailure(it) }
        }
    }

    fun ensureLoaded(tab: HentaiMamaLibraryTab) {
        val s = _state.value
        when (tab) {
            HentaiMamaLibraryTab.SERIES -> if (!s.series.loaded && !s.series.loading) load(tab, true)
            HentaiMamaLibraryTab.EPISODES -> if (!s.episodes.loaded && !s.episodes.loading) load(tab, true)
            HentaiMamaLibraryTab.HISTORY -> if (!s.history.loaded && !s.history.loading) load(tab, true)
            HentaiMamaLibraryTab.PLAYLISTS -> if (s.account == null) loadAccount()
        }
    }

    fun loadMore(tab: HentaiMamaLibraryTab) {
        val s = _state.value
        val ls = when (tab) {
            HentaiMamaLibraryTab.SERIES -> s.series.hasNext to s.series.loading
            HentaiMamaLibraryTab.EPISODES -> s.episodes.hasNext to s.episodes.loading
            HentaiMamaLibraryTab.HISTORY -> s.history.hasNext to s.history.loading
            HentaiMamaLibraryTab.PLAYLISTS -> false to true
        }
        if (ls.first && !ls.second) load(tab, false)
    }

    fun refresh(tab: HentaiMamaLibraryTab) {
        if (tab == HentaiMamaLibraryTab.PLAYLISTS) loadAccount(force = true) else load(tab, true)
    }

    fun setSort(sort: String) {
        if (sort == _state.value.sort) return
        _state.update {
            it.copy(
                sort = sort,
                series = HentaiMamaListState(),
                episodes = HentaiMamaListState(),
            )
        }
    }

    private fun <T> HentaiMamaListState<T>.merged(
        page: HentaiMamaAccountPage<T>,
        reset: Boolean,
        key: (T) -> Any,
    ) = copy(
        items = (if (reset) page.items else items + page.items).distinctBy(key),
        page = page.page,
        hasNext = page.hasNext,
        loading = false,
        loaded = true,
        error = null,
    )

    private fun load(tab: HentaiMamaLibraryTab, reset: Boolean) {
        val sort = _state.value.sort
        viewModelScope.launch {
            when (tab) {
                HentaiMamaLibraryTab.SERIES -> {
                    val next = if (reset) 1 else _state.value.series.page + 1
                    _state.update { it.copy(series = it.series.copy(loading = true, error = null)) }
                    hentaiMamaAccountRepo.get().getFavoriteSeries(next, sort)
                        .onSuccess { p ->
                            _state.update { it.copy(series = it.series.merged(p, reset) { c -> c.slug }) }
                        }
                        .onFailure { e ->
                            _state.update {
                                it.copy(series = it.series.copy(loading = false, loaded = true, error = e.message ?: "error"))
                            }
                            handleFailure(e)
                        }
                }

                HentaiMamaLibraryTab.EPISODES -> {
                    val next = if (reset) 1 else _state.value.episodes.page + 1
                    _state.update { it.copy(episodes = it.episodes.copy(loading = true, error = null)) }
                    hentaiMamaAccountRepo.get().getFavoriteEpisodes(next, sort)
                        .onSuccess { p ->
                            _state.update { it.copy(episodes = it.episodes.merged(p, reset) { e -> e.url }) }
                        }
                        .onFailure { e ->
                            _state.update {
                                it.copy(episodes = it.episodes.copy(loading = false, loaded = true, error = e.message ?: "error"))
                            }
                            handleFailure(e)
                        }
                }

                HentaiMamaLibraryTab.HISTORY -> {
                    val next = if (reset) 1 else _state.value.history.page + 1
                    _state.update { it.copy(history = it.history.copy(loading = true, error = null)) }
                    hentaiMamaAccountRepo.get().getHistory(next)
                        .onSuccess { p ->
                            _state.update { it.copy(history = it.history.merged(p, reset) { e -> e.url }) }
                        }
                        .onFailure { e ->
                            _state.update {
                                it.copy(history = it.history.copy(loading = false, loaded = true, error = e.message ?: "error"))
                            }
                            handleFailure(e)
                        }
                }

                HentaiMamaLibraryTab.PLAYLISTS -> loadAccount(force = true)
            }
        }
    }

    fun unfavorite(card: SeriesCard) {
        val postId = card.postId ?: return
        val nonce = card.nonce ?: return
        viewModelScope.launch {
            hentaiMamaAccountRepo.get().toggleFavorite(postId, nonce)
                .onSuccess { nowFavorited ->
                    if (!nowFavorited) {
                        _state.update { st ->
                            st.copy(series = st.series.copy(items = st.series.items.filterNot { it.slug == card.slug }))
                        }
                    }
                }
                .onFailure { handleFailure(it) }
        }
    }

    fun clearHistory(onDone: (String) -> Unit) {
        viewModelScope.launch {
            hentaiMamaAccountRepo.get().clearHistory()
                .onSuccess { msg ->
                    _state.update { it.copy(history = HentaiMamaListState(loaded = true)) }
                    onDone(msg)
                }
                .onFailure { handleFailure(it) }
        }
    }

    fun setHistoryPaused(paused: Boolean) {
        viewModelScope.launch {
            hentaiMamaAccountRepo.get().setHistoryPaused(paused)
                .onSuccess { now -> _state.update { it.copy(historyPaused = now) } }
                .onFailure { handleFailure(it) }
        }
    }

    fun setFavoritesPublic(type: String, public: Boolean) {
        viewModelScope.launch {
            hentaiMamaAccountRepo.get().setFavoritesPublic(type, public)
                .onSuccess { now ->
                    _state.update { st ->
                        val acc = st.account ?: return@update st
                        st.copy(
                            account = if (type == "series") acc.copy(seriesPublic = now)
                            else acc.copy(episodesPublic = now),
                        )
                    }
                }
                .onFailure { handleFailure(it) }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun handleFailure(e: Throwable) {
        if (e is HentaiMamaNotSignedInException) {
            hentaiMamaAuth.get().onSessionRejected()
            _state.update { it.copy(sessionExpired = true) }
        } else {
            _state.update { it.copy(message = e.message) }
        }
    }
}
