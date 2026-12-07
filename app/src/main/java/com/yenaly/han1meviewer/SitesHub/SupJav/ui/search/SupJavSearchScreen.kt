package com.yenaly.han1meviewer.SitesHub.SupJav.ui.search

import com.yenaly.han1meviewer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableIntStateOf
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.CrossSiteHit
import com.yenaly.han1meviewer.ui.component.CrossSiteResultsGrid
import com.yenaly.han1meviewer.ui.component.CrossSiteSearch
import com.yenaly.han1meviewer.ui.component.CrossSiteState
import com.yenaly.han1meviewer.ui.component.CrossSiteSelector
import com.yenaly.han1meviewer.ui.navigation.PendingVideoOpen
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.home.SupJavListViewModel
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.home.SupJavSource
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.home.SupJavVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@Composable
fun SupJavSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onOpenOtherSite: (PendingVideoOpen) -> Unit = {},
    viewModel: SupJavListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }

    val context = LocalContext.current
    var crossSelected by remember { mutableStateOf(setOf(SiteType.SUPJAV)) }
    var crossStates by remember { mutableStateOf<Map<SiteType, CrossSiteState>>(emptyMap()) }
    val otherSites = remember { CrossSiteSearch.otherSites(SiteType.SUPJAV) }
    val allSites = remember { CrossSiteSearch.searchableWith(SiteType.SUPJAV) }
    val activeOthers = otherSites.filter { it in crossSelected }
    val crossEnabled = activeOthers.isNotEmpty()
    var crossRetry by remember { mutableIntStateOf(0) }
    val queryIsCode = CrossSiteSearch.looksLikeJavCode(query)
    val crossActive = crossEnabled && CrossSiteSearch.looksLikeJavCode(submitted)

    LaunchedEffect(queryIsCode) { if (!queryIsCode) crossSelected = setOf(SiteType.SUPJAV) }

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

        val code = SupJavConstants.parseVideoReference(submitted)
        if (code != null) {
            onNavigateToVideo(code)
            submitted = ""
        } else {
            viewModel.setSource(SupJavSource.Search(submitted))
        }
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.SUPJAV,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = stringResource(R.string.supjav_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(modifier = Modifier
            .fillMaxSize()
            .padding(padding)) {
            if (queryIsCode) {
                CrossSiteSelector(
                    own = SiteType.SUPJAV,
                    sites = allSites,
                    selected = crossSelected,
                    states = crossStates,
                    onChange = { crossSelected = it },
                )
            }
            if (submitted.isBlank()) {
                SiteSearchPrompt(
    stringResource(R.string.supjav_search_prompt),
    site = SiteType.SUPJAV,
    query = query,
    onPick = { query = it; submitted = it.trim() },
)
            } else if (crossActive && !(state.items.isEmpty() && state.isLoading)) {
                CrossSiteResultsGrid(
                    ownSite = SiteType.SUPJAV,
                    ownHits = state.items.map {
                        CrossSiteHit(SiteType.SUPJAV, it.title, it.coverUrl, it.videoCode)
                    },
                    otherSites = activeOthers,
                    ownSelected = SiteType.SUPJAV in crossSelected,
                    otherStates = crossStates,
                    isLoadingMore = state.isLoadingMore,
                    onReachEnd = { viewModel.loadMore() },
                    onOpen = { hit ->
                        if (hit.site == SiteType.SUPJAV) onNavigateToVideo(hit.videoCode)
                        else onOpenOtherSite(hit.toOpenRequest())
                    },
                    onRetryOther = { crossRetry++ },
                )
            } else {
                SupJavVideoGrid(
                    state = state,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = stringResource(R.string.supjav_no_results),
                )
            }
        }
    }
}
