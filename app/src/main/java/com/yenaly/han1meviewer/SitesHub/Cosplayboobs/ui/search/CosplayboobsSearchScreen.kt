package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.search

import com.yenaly.han1meviewer.SiteType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsCard
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTerm
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsRepo
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsCardGrid
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsListViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsSource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import kotlinx.coroutines.delay

@Composable
fun CosplayboobsSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToPost: (String) -> Unit,
    onNavigateToTerm: (CosplayboobsTerm) -> Unit,
    viewModel: CosplayboobsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var suggestions by remember { mutableStateOf<List<CosplayboobsCard>>(emptyList()) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2 || q == submitted) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(300)
        suggestions = CosplayboobsRepo.instance().liveSearch(q).getOrDefault(emptyList())
    }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect
        val slug = CosplayboobsConstants.parsePostReference(submitted)
        if (slug != null) {
            onNavigateToPost(slug)
            submitted = ""
        } else {
            suggestions = emptyList()
            viewModel.setSource(CosplayboobsSource.Search(submitted))
        }
    }
    LaunchedEffect(Unit) { if (initialQuery.isNullOrBlank()) focus.requestFocus() }

    fun submit() {
        submitted = query.trim()
        keyboard?.hide()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.COSPLAYBOOBS,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submit() },
                onBack = onBack,
                hint = stringResource(R.string.cosplayboobs_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                suggestions.isNotEmpty() -> SuggestionList(suggestions, onNavigateToPost)
                submitted.isBlank() -> SiteSearchPrompt(
    stringResource(R.string.cosplayboobs_search_prompt),
    site = SiteType.COSPLAYBOOBS,
    query = query,
    onPick = { query = it; submit() },
)
                else -> CosplayboobsCardGrid(
                    state = state,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenPost = onNavigateToPost,
                    onOpenTerm = onNavigateToTerm,
                    emptyHint = stringResource(R.string.cosplayboobs_no_results),
                )
            }
        }
    }
}

@Composable
private fun SuggestionList(items: List<CosplayboobsCard>, onOpen: (String) -> Unit) {
    val imageLoader = CosplayboobsImageLoader.get(LocalContext.current)
    LazyColumn(Modifier.fillMaxSize()) {
        items(items, key = { it.slug }) { card ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(card.slug) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RetryableImage(
                    model = card.coverUrl,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    contentScale = ContentScale.Crop,
                    imageLoader = imageLoader,
                )
                Text(
                    text = card.title,
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
