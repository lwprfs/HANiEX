package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.search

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidListSource
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidListViewModel
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt

@Composable
fun ThotvidSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    videoViewModel: ThotvidListViewModel = hiltViewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect

        val code = ThotvidConstants.parseVideoReference(submitted)
        if (code != null) {
            onNavigateToVideo(code)
            submitted = ""
            return@LaunchedEffect
        }
        videoViewModel.setSource(ThotvidListSource.Search(submitted))
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.THOTVID,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = stringResource(R.string.thotvid_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (submitted.isBlank()) {
                SiteSearchPrompt(
    stringResource(R.string.thotvid_search_prompt),
    site = SiteType.THOTVID,
    query = query,
    onPick = { query = it; submitted = it.trim() },
)
            } else {
                ThotvidVideoGrid(
                    state = videoState,
                    onRetry = { videoViewModel.refresh() },
                    onLoadMore = { videoViewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = stringResource(R.string.thotvid_no_results),
                )
            }
        }
    }
}
