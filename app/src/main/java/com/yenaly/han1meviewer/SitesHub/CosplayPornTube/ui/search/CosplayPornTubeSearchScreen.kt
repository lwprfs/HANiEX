package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.search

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
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.home.CosplayPornTubeListSource
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.home.CosplayPornTubeListViewModel
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.home.CosplayPornTubeVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt

@Composable
fun CosplayPornTubeSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    videoViewModel: CosplayPornTubeListViewModel = hiltViewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect

        val code = CosplayPornTubeConstants.parseVideoReference(submitted)
        if (code != null) {
            onNavigateToVideo(code)
            submitted = ""
            return@LaunchedEffect
        }
        videoViewModel.setSource(CosplayPornTubeListSource.Search(submitted))
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.COSPLAYPORNTUBE,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = stringResource(R.string.cosplayporntube_search_hint),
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
                    stringResource(R.string.cosplayporntube_search_prompt),
                    site = SiteType.COSPLAYPORNTUBE,
                    query = query,
                    onPick = { query = it; submitted = it.trim() },
                )

                else -> CosplayPornTubeVideoGrid(
                    state = videoState,
                    onRetry = { videoViewModel.refresh() },
                    onLoadMore = { videoViewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = stringResource(R.string.cosplayporntube_no_results),
                )
            }
        }
    }
}
