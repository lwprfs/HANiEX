package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.browse

import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.ElevatedCard
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruImageLoader
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruEntity
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class JavGuruIndexUiState(
    val items: List<JavGuruEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class JavGuruIndexViewModel @Inject constructor(
    private val javGuruRepo: Lazy<JavGuruRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(JavGuruIndexUiState())
    val state: StateFlow<JavGuruIndexUiState> = _state.asStateFlow()

    private var path: String? = null
    private var page = 1
    private var job: Job? = null

    fun load(newPath: String, force: Boolean = false) {
        if (!force && newPath == path && _state.value.items.isNotEmpty()) return
        path = newPath
        page = 1
        job?.cancel()
        _state.value = JavGuruIndexUiState(isLoading = true)
        job = viewModelScope.launch {
            javGuruRepo.get().index(newPath, 1)
                .onSuccess {
                    _state.value = JavGuruIndexUiState(items = it.items, hasNext = it.hasNext)
                }
                .onFailure {
                    _state.value = JavGuruIndexUiState(error = it.message ?: it.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        path?.let { load(it, force = true) }
    }

    fun loadMore() {
        val cur = _state.value
        val p = path ?: return
        if (cur.isLoading || cur.isLoadingMore || !cur.hasNext) return
        _state.value = cur.copy(isLoadingMore = true)
        job = viewModelScope.launch {
            val next = page + 1
            javGuruRepo.get().index(p, next)
                .onSuccess { result ->
                    page = next
                    val old = _state.value
                    _state.value = old.copy(
                        items = (old.items + result.items).distinctBy { it.type + "/" + it.group },
                        isLoadingMore = false,
                        hasNext = result.hasNext,
                    )
                }
                .onFailure { _state.value = _state.value.copy(isLoadingMore = false) }
        }
    }
}

@Composable
fun JavGuruIndexScreen(
    title: String,
    path: String,
    type: String,
    onBack: () -> Unit,
    onOpenEntity: (title: String, type: String, group: String) -> Unit,
    viewModel: JavGuruIndexViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(path) { viewModel.load(path) }

    val filtered = remember(state.items, query) {
        val q = query.trim()
        if (q.isEmpty()) state.items
        else state.items.filter { it.title.contains(q, ignoreCase = true) || it.group.contains(q, ignoreCase = true) }
    }

    val gridState = rememberLazyGridState()
    val useGrid = remember(state.items) { state.items.any { it.imageUrl.isNotBlank() } }
    val nearEnd by remember(listState, gridState, useGrid) {
        derivedStateOf {
            val last: Int
            val total: Int
            if (useGrid) {
                val info = gridState.layoutInfo
                last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                total = info.totalItemsCount
            } else {
                val info = listState.layoutInfo
                last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                total = info.totalItemsCount
            }
            total > 0 && last >= total - 6
        }
    }
    LaunchedEffect(listState, gridState, state.items.size) {
        snapshotFlow { nearEnd }.distinctUntilChanged().filter { it }.collect { viewModel.loadMore() }
    }
    LaunchedEffect(query, filtered.size, state.hasNext, state.isLoadingMore) {
        if (query.isNotBlank() && filtered.isEmpty() && state.hasNext && !state.isLoadingMore) {
            viewModel.loadMore()
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                state = rememberSyncedTextFieldState(query, { query = it }),
                lineLimits = TextFieldLineLimits.SingleLine,
                label = { Text("Filter $title") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = {
                    val q = query.trim()
                    if (q.isNotEmpty() && filtered.isEmpty()) {
                        onOpenEntity(q, type, JavGuruConstants.slugify(q))
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.items.isEmpty() && state.isLoading -> SiteLoadingContent()
                    state.items.isEmpty() && state.error != null ->
                        SiteErrorContent(message = state.error!!, onRetry = { viewModel.refresh() })
                    filtered.isEmpty() && query.isBlank() -> SiteEmptyContent(hint = "Nothing here")
                    useGrid -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(130.dp),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        gridItems(filtered, key = { it.type + "/" + it.group }) { e ->
                            JavGuruEntityCard(e, onClick = { onOpenEntity(e.title, e.type, e.group) })
                        }
                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) { CircularProgressIndicator() }
                            }
                        }
                    }
                    else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        items(filtered, key = { it.type + "/" + it.group }) { e ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenEntity(e.title, e.type, e.group) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    e.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (e.count.isNotBlank()) {
                                    Text(
                                        e.count,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 12.dp),
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                        if (state.isLoadingMore) {
                            item {
                                Box(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) { CircularProgressIndicator() }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JavGuruEntityCard(entity: JavGuruEntity, onClick: () -> Unit) {
    val imageLoader = JavGuruImageLoader.get(LocalContext.current)
    ElevatedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column {
            if (entity.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = entity.imageUrl,
                    imageLoader = imageLoader,
                    contentDescription = entity.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                )
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    entity.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entity.count.isNotBlank()) {
                    Text(
                        entity.count,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
