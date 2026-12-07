package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.browse

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTerm
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsCardGrid
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsListViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsSource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold

@Composable
fun CosplayboobsBrowseScreen(
    onNavigateToPost: (String) -> Unit,
    onNavigateToTerm: (CosplayboobsTerm) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CosplayboobsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedKey by rememberSaveable { mutableStateOf(CosplayboobsConstants.PAGES_SECTIONS.first().key) }
    val selected = CosplayboobsConstants.PAGES_SECTIONS.firstOrNull { it.key == selectedKey }
        ?: CosplayboobsConstants.PAGES_SECTIONS.first()

    LaunchedEffect(selected.key) {
        viewModel.setSource(CosplayboobsSource.Page(selected.path, selected.collectTerms))
    }

    HanimeScaffold(
        title = stringResource(R.string.hub_pages_title),
        onBack = null,
        modifier = modifier,
    ) { padding ->
        val gridState = rememberLazyGridState()
        Box(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            SitePullToRefresh(
                loading = state.isLoading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                CosplayboobsCardGrid(
                    header = {
                        SiteChipRow(
                            options = CosplayboobsConstants.PAGES_SECTIONS,
                            selected = selected,
                            label = { it.title },
                            onSelect = { selectedKey = it.key },
                            key = { it.key },
                            horizontalPadding = 0.dp,
                        )
                    },
                    state = state,
                    gridState = gridState,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenPost = onNavigateToPost,
                    onOpenTerm = onNavigateToTerm,
                )
            }
            SiteScrollToTopButton(gridState)
        }
    }
}
