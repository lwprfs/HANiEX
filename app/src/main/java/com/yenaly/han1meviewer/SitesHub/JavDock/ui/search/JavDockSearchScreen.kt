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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
import com.yenaly.han1meviewer.ui.component.CrossSiteSelector
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt
import com.yenaly.han1meviewer.ui.navigation.PendingVideoOpen

@Composable
fun JavDockSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onOpenOtherSite: (PendingVideoOpen) -> Unit = {},
    videoViewModel: JavDockListViewModel = hiltViewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val focus = remember { FocusRequester() }

    val context = LocalContext.current
    var crossSelected by remember { mutableStateOf(setOf(SiteType.JAVDOCK)) }
    var crossStates by remember { mutableStateOf<Map<SiteType, CrossSiteState>>(emptyMap()) }
    var crossRetry by remember { mutableIntStateOf(0) }
    val otherSites = remember { CrossSiteSearch.otherSites(SiteType.JAVDOCK) }
    val allSites = remember { CrossSiteSearch.searchableWith(SiteType.JAVDOCK) }
    val activeOthers = otherSites.filter { it in crossSelected }
    val crossEnabled = activeOthers.isNotEmpty()
    val queryIsCode = CrossSiteSearch.looksLikeJavCode(query)
    val crossActive = crossEnabled && CrossSiteSearch.looksLikeJavCode(submitted)

    LaunchedEffect(queryIsCode) { if (!queryIsCode) crossSelected = setOf(SiteType.JAVDOCK) }

    LaunchedEffect(activeOthers, submitted, crossRetry) {
        if (!crossEnabled || !CrossSiteSearch.looksLikeJavCode(submitted)) {
            crossStates = emptyMap()
            return@LaunchedEffect
        }
        CrossSiteSearch.searchAll(context, activeOthers, submitted) { site, st ->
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
                historySite = SiteType.JAVDOCK,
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
                CrossSiteSelector(
                    own = SiteType.JAVDOCK,
                    sites = allSites,
                    selected = crossSelected,
                    states = crossStates,
                    onChange = { crossSelected = it },
                )
            }
            if (submitted.isBlank()) {
                SiteSearchPrompt(
    stringResource(R.string.javdock_search_prompt),
    site = SiteType.JAVDOCK,
    query = query,
    onPick = { query = it; submitted = it.trim() },
)
            } else if (crossActive && !(videoState.items.isEmpty() && videoState.isLoading)) {
                CrossSiteResultsGrid(
                    ownSite = SiteType.JAVDOCK,
                    ownHits = videoState.items.map {
                        CrossSiteHit(SiteType.JAVDOCK, it.title, it.coverUrl, it.videoCode)
                    },
                    otherSites = activeOthers,
                    ownSelected = SiteType.JAVDOCK in crossSelected,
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
