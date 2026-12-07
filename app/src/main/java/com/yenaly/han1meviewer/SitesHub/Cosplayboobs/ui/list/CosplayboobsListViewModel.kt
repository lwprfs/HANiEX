package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsCard
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsListPage
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTerm
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface CosplayboobsSource {

    data class Page(val path: String, val collectTerms: Boolean = false) : CosplayboobsSource
    data class Search(val query: String) : CosplayboobsSource
}

data class CosplayboobsListUiState(
    val cards: List<CosplayboobsCard> = emptyList(),
    val terms: List<CosplayboobsTerm> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class CosplayboobsListViewModel @Inject constructor(
    private val cosplayboobsRepo: Lazy<CosplayboobsRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(CosplayboobsListUiState())
    val state: StateFlow<CosplayboobsListUiState> = _state.asStateFlow()

    private var source: CosplayboobsSource? = null
    private var nextUrl: String? = null
    private var page = 1
    private var job: Job? = null
    private var thumbJob: Job? = null

    fun setSource(newSource: CosplayboobsSource, force: Boolean = false) {
        if (!force && newSource == source && (_state.value.cards.isNotEmpty() || _state.value.terms.isNotEmpty())) return
        source = newSource
        page = 1
        nextUrl = null
        job?.cancel()
        thumbJob?.cancel()
        _state.value = CosplayboobsListUiState(isLoading = true)
        job = viewModelScope.launch {
            fetch(newSource, firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = CosplayboobsListUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val src = source ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            val url = nextUrl ?: guessNextUrl(src, page + 1)
            fetch(src, url)
                .onSuccess { result ->
                    page++
                    nextUrl = result.nextUrl
                    _state.update { old ->
                        val merged = (old.cards + result.cards).distinctBy { it.slug }
                        old.copy(
                            cards = merged,
                            isLoadingMore = false,
                            hasNext = result.hasNext && merged.size > old.cards.size,
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false, hasNext = false) } }
        }
    }

    private fun applyFirst(result: CosplayboobsListPage) {
        nextUrl = result.nextUrl
        _state.value = CosplayboobsListUiState(
            cards = result.cards,
            terms = result.terms,
            hasNext = result.hasNext && result.cards.isNotEmpty(),
        )
        fillMissingThumbs(result.terms)
    }

    private fun fillMissingThumbs(terms: List<CosplayboobsTerm>) {
        thumbJob?.cancel()
        val missing = terms.filter { it.thumbUrl.isBlank() }
        if (missing.isEmpty()) return
        thumbJob = viewModelScope.launch {
            val cached = missing.mapNotNull { t -> thumbCache[t.path]?.let { t.path to it } }.toMap()
            if (cached.isNotEmpty()) applyThumbs(cached)
            val todo = missing.filter { it.path !in cached }
            val gate = Semaphore(3)
            coroutineScope {
                for (term in todo) {
                    launch {
                        gate.withPermit {
                            val cover = cosplayboobsRepo.get().page(
                                CosplayboobsConstants.pageUrl(term.path), collectTerms = false,
                            ).getOrNull()?.cards?.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl
                            if (!cover.isNullOrBlank()) {
                                thumbCache[term.path] = cover
                                applyThumbs(mapOf(term.path to cover))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun applyThumbs(byPath: Map<String, String>) {
        _state.update { old ->
            old.copy(
                terms = old.terms.map { t ->
                    if (t.thumbUrl.isNotBlank()) t else byPath[t.path]?.let { t.copy(thumbUrl = it) } ?: t
                },
            )
        }
    }

    private fun firstUrl(src: CosplayboobsSource): String = when (src) {
        is CosplayboobsSource.Page -> CosplayboobsConstants.pageUrl(src.path)
        is CosplayboobsSource.Search -> CosplayboobsConstants.searchUrl(src.query)
    }

    private fun guessNextUrl(src: CosplayboobsSource, n: Int): String = when (src) {
        is CosplayboobsSource.Page -> CosplayboobsConstants.pagedUrl(src.path, n)
        is CosplayboobsSource.Search -> CosplayboobsConstants.searchUrl(src.query, n)
    }

    private suspend fun fetch(src: CosplayboobsSource, url: String): Result<CosplayboobsListPage> =
        cosplayboobsRepo.get().page(url, collectTerms = (src as? CosplayboobsSource.Page)?.collectTerms == true)

    private companion object {
        val thumbCache = ConcurrentHashMap<String, String>()
    }
}
