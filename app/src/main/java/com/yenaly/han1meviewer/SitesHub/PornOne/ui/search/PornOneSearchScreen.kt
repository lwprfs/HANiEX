package com.yenaly.han1meviewer.SitesHub.PornOne.ui.search

import com.yenaly.han1meviewer.SiteType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneListSource
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneListViewModel
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt

@Composable
fun PornOneSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    videoViewModel: PornOneListViewModel = hiltViewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect

        val code = PornOneConstants.parseVideoReference(submitted)
        if (code != null) {
            onNavigateToVideo(code)
            submitted = ""
            return@LaunchedEffect
        }
        videoViewModel.setSource(PornOneListSource.Search(submitted))
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.PORNONE,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = stringResource(R.string.pornone_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                submitted.isBlank() -> SiteSearchPrompt(
    stringResource(R.string.pornone_search_prompt),
    site = SiteType.PORNONE,
    query = query,
    onPick = { query = it; submitted = it.trim() },
)
                else -> PornOneVideoGrid(
                    state = videoState,
                    onRetry = { videoViewModel.refresh() },
                    onLoadMore = { videoViewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = stringResource(R.string.pornone_no_results),
                )
            }
        }
    }
}
