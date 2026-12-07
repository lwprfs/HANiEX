package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.search

import com.yenaly.han1meviewer.SiteType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list.StrawberryFieldsCardGrid
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.list.StrawberryFieldsListViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@Composable
fun StrawberryFieldsSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToPost: (String) -> Unit,
    viewModel: StrawberryFieldsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var kindKey by rememberSaveable { mutableStateOf(StrawberryFieldsConstants.SECTION_SETS.key) }
    val kinds = listOf(
        StrawberryFieldsConstants.SECTION_SETS,
        StrawberryFieldsConstants.SECTION_VIDEOS,
        StrawberryFieldsConstants.SECTION_MODELS,
    )
    val kind = kinds.first { it.key == kindKey }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted, kindKey) {
        if (submitted.isBlank()) return@LaunchedEffect
        val slug = StrawberryFieldsConstants.parsePostReference(submitted)
        if (slug != null) {
            onNavigateToPost(slug)
            submitted = ""
        } else {
            viewModel.setSource(StrawberryFieldsConstants.searchPath(kind, submitted))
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
                historySite = SiteType.STRAWBERRYFIELDS,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submit() },
                onBack = onBack,
                hint = stringResource(R.string.strawberryfields_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SiteChipRow(
                options = kinds,
                selected = kind,
                label = { it.title },
                onSelect = { kindKey = it.key },
                key = { it.key },
            )
            if (submitted.isBlank()) {
                SiteSearchPrompt(
    stringResource(R.string.strawberryfields_search_prompt),
    site = SiteType.STRAWBERRYFIELDS,
    query = query,
    onPick = { query = it; submit() },
)
            } else {
                StrawberryFieldsCardGrid(
                    state = state,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenPost = onNavigateToPost,
                    emptyHint = stringResource(R.string.strawberryfields_no_results),
                )
            }
        }
    }
}
