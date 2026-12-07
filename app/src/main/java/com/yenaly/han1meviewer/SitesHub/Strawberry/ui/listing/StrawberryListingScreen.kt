package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.listing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryFilterOption
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryListingFilters
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryListingPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryPageInfo
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoCard
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetworkRepo
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.components.StrawberryVideoCardItem
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.components.rememberStrawberryWatched
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.home.InfiniteScrollFooter
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberryListingScreen(
    title: String,
    path: String,
    extraQuery: Map<String, String> = emptyMap(),
    onBack: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onLoadFailure: (String) -> Unit = {},
) {
    val gridState = rememberLazyGridState()
    val watchedIds = rememberStrawberryWatched()
    val scope = rememberCoroutineScope()
    val columns = rememberVideoGridColumns()

    var currentPath by remember(path) { mutableStateOf(path) }
    var filters by remember(path) { mutableStateOf(StrawberryListingFilters()) }
    var cards by remember { mutableStateOf<List<StrawberryVideoCard>>(emptyList()) }
    var meta by remember { mutableStateOf<StrawberryListingPage?>(null) }
    var state by remember { mutableStateOf<PageLoadingState<*>?>(null) }
    var pageInfo by remember { mutableStateOf<StrawberryPageInfo?>(null) }
    var loadedPage by remember { mutableIntStateOf(1) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hiddenLocked by remember { mutableIntStateOf(0) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun load(page: Int, replace: Boolean) {
        if (!replace && isLoadingMore) return
        job?.cancel()
        isLoadingMore = true
        if (replace) {
            state = PageLoadingState.Loading
            cards = emptyList()
            hiddenLocked = 0
        }
        job = scope.launch {
            StrawberryNetworkRepo.instance().getListing(currentPath, page, filters, extraQuery).collect { s ->
                state = s
                when (s) {
                    is PageLoadingState.Success -> {
                        val result = s.info
                        cards = if (replace) result.cards
                        else (cards + result.cards).distinctBy { it.videoId }
                        pageInfo = result.pageInfo
                        loadedPage = page
                        hiddenLocked += result.hiddenLockedCount
                        if (replace || meta == null) meta = result
                        isLoadingMore = false
                    }
                    is PageLoadingState.NoMoreData -> {
                        pageInfo = pageInfo?.copy(total = loadedPage)
                        isLoadingMore = false
                    }
                    is PageLoadingState.Error -> isLoadingMore = false
                    is PageLoadingState.Loading -> Unit
                }
            }
        }
    }

    LaunchedEffect(currentPath, filters) { load(1, replace = true) }

    LaunchedEffect(gridState) {
        snapshotFlow {
            val info = gridState.layoutInfo
            info.totalItemsCount to (info.visibleItemsInfo.lastOrNull()?.index ?: -1)
        }.distinctUntilChanged().collect { (total, last) ->
            val info = pageInfo
            if (total > 4 && last >= total - 4 && !isLoadingMore && info != null &&
                loadedPage < info.total
            ) {
                load(loadedPage + 1, replace = false)
            }
        }
    }

    LaunchedEffect(state) {
        val s = state
        if (s is PageLoadingState.Error && cards.isEmpty()) {
            onLoadFailure(s.throwable.message ?: "")
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            val listing = meta
            val hasFilters = listing != null && (
                listing.typeFilters.isNotEmpty() || listing.genderFilters.isNotEmpty() ||
                    listing.sortFilters.isNotEmpty() || listing.timeShortcuts.isNotEmpty()
                )
            when {
                state is PageLoadingState.Loading && cards.isEmpty() -> SiteLoadingContent()
                state is PageLoadingState.Error && cards.isEmpty() -> {
                    val err = state as PageLoadingState.Error
                    SiteErrorContent(
                        message = err.throwable.message ?: stringResource(R.string.site_failed),
                        onRetry = { load(1, replace = true) },
                    )
                }
                cards.isEmpty() && !hasFilters -> SiteEmptyContent(
                    hint = listing?.emptyMessage ?: stringResource(R.string.strawberry_empty_list),
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SpacingNormal),
                    horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
                    verticalArrangement = Arrangement.spacedBy(SpacingNormal),
                    enableItemAnimation = false,
                ) {
                    if (listing != null && hasFilters) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            FilterHeader(
                                listing = listing,
                                filters = filters,
                                onType = { v -> filters = filters.copy(type = v) },
                                onGender = { v -> filters = filters.copy(gender = v) },
                                onSort = { v -> filters = filters.copy(sort = v) },
                                onTime = { file ->
                                    val dir = currentPath.substringBeforeLast('/', "")
                                    currentPath = if (dir.isEmpty()) file else "$dir/$file"
                                },
                            )
                        }
                    }
                    if (hiddenLocked > 0) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(R.string.strawberry_locked_hidden, hiddenLocked),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                    if (cards.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = listing?.emptyMessage
                                        ?: stringResource(R.string.strawberry_empty_list),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    items(cards, key = { it.videoId }) { card ->
                        StrawberryVideoCardItem(
                            card = card,
                            onClick = { onOpenVideo(card.videoId) },
                            isWatched = card.videoId in watchedIds,
                        )
                    }
                    if (cards.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            InfiniteScrollFooter(isLoadingMore = isLoadingMore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterHeader(
    listing: StrawberryListingPage,
    filters: StrawberryListingFilters,
    onType: (String?) -> Unit,
    onGender: (String?) -> Unit,
    onSort: (String?) -> Unit,
    onTime: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FilterGroupRow(
            label = stringResource(R.string.strawberry_filter_type),
            options = listing.typeFilters,
            selected = filters.type,
            onSelect = onType,
        )
        FilterGroupRow(
            label = stringResource(R.string.strawberry_filter_gender),
            options = listing.genderFilters,
            selected = filters.gender,
            onSelect = onGender,
        )
        FilterGroupRow(
            label = stringResource(R.string.strawberry_filter_sort),
            options = listing.sortFilters,
            selected = filters.sort,
            onSelect = onSort,
        )
        if (listing.timeShortcuts.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.strawberry_filter_period),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(end = 8.dp),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listing.timeShortcuts, key = { it.value }) { opt ->
                        FilterChip(
                            selected = opt.isActive,
                            onClick = { onTime(opt.value) },
                            label = { Text(opt.label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterGroupRow(
    label: String,
    options: List<StrawberryFilterOption>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    if (options.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(end = 8.dp),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(options, key = { it.value }) { opt ->
                val isSelected = selected == opt.value || (selected == null && opt.isActive)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(if (selected == opt.value) null else opt.value) },
                    label = { Text(opt.label) },
                )
            }
        }
    }
}
