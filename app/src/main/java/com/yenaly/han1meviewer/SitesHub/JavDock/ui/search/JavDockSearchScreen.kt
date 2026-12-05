package com.yenaly.han1meviewer.SitesHub.JavDock.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.home.JavDockListSource
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.home.JavDockListViewModel
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.home.JavDockVideoGrid
import com.yenaly.han1meviewer.ui.component.CrossSiteHit
import com.yenaly.han1meviewer.ui.component.CrossSiteResultsGrid
import com.yenaly.han1meviewer.ui.component.CrossSiteSearch
import com.yenaly.han1meviewer.ui.component.CrossSiteState
import com.yenaly.han1meviewer.ui.component.CrossSiteToggle
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt
import com.yenaly.han1meviewer.ui.navigation.PendingVideoOpen

@Composable
fun JavDockSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onOpenOtherSite: (PendingVideoOpen) -> Unit = {},
    videoViewModel: JavDockListViewModel = viewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val focus = remember { FocusRequester() }

    val context = LocalContext.current
    var crossEnabled by remember { mutableStateOf(false) }
    var crossStates by remember { mutableStateOf<Map<SiteType, CrossSiteState>>(emptyMap()) }
    var crossRetry by remember { mutableIntStateOf(0) }
    val otherSites = remember { CrossSiteSearch.otherSites(SiteType.JAVDOCK) }
    val queryIsCode = CrossSiteSearch.looksLikeJavCode(query)
    val crossActive = crossEnabled && CrossSiteSearch.looksLikeJavCode(submitted)

    LaunchedEffect(queryIsCode) { if (!queryIsCode) crossEnabled = false }

    LaunchedEffect(crossEnabled, submitted, crossRetry) {
        if (!crossEnabled || !CrossSiteSearch.looksLikeJavCode(submitted)) {
            crossStates = emptyMap()
            return@LaunchedEffect
        }
        CrossSiteSearch.searchAll(context, otherSites, submitted) { site, st ->
            crossStates = crossStates + (site to st)
        }
    }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect

        val code = JavDockConstants.parseVideoReference(submitted)
        if (code != null) {
            onNavigateToVideo(code)
            submitted = ""
            return@LaunchedEffect
        }
        videoViewModel.setSource(JavDockListSource.Search(submitted))
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = stringResource(R.string.javdock_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (queryIsCode) {
                CrossSiteToggle(
                    otherSites = otherSites,
                    enabled = crossEnabled,
                    states = crossStates,
                    onToggle = { crossEnabled = it },
                )
            }
            if (submitted.isBlank()) {
                SiteSearchPrompt(stringResource(R.string.javdock_search_prompt))
            } else if (crossActive && !(videoState.items.isEmpty() && videoState.isLoading)) {
                CrossSiteResultsGrid(
                    ownSite = SiteType.JAVDOCK,
                    ownHits = videoState.items.map {
                        CrossSiteHit(SiteType.JAVDOCK, it.title, it.coverUrl, it.videoCode)
                    },
                    otherSites = otherSites,
                    otherStates = crossStates,
                    isLoadingMore = videoState.isLoadingMore,
                    onReachEnd = { videoViewModel.loadMore() },
                    onOpen = { hit ->
                        if (hit.site == SiteType.JAVDOCK) onNavigateToVideo(hit.videoCode)
                        else onOpenOtherSite(hit.toOpenRequest())
                    },
                    onRetryOther = { crossRetry++ },
                )
            } else {
                JavDockVideoGrid(
                    state = videoState,
                    onRetry = { videoViewModel.refresh() },
                    onLoadMore = { videoViewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = stringResource(R.string.javdock_no_results),
                )
            }
        }
    }
}
