package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.navigation.main

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.preview.getchupreview.GetchuPreviewDetailScreen
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.preview.getchupreview.GetchuPreviewScreen
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.preview.getchupreview.GetchuPreviewViewModel
import com.yenaly.han1meviewer.ui.navigation.main.GetchuPreviewDetailRoute

@Composable
fun GetchuPreviewRouteScreen(
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
) {
    val viewModel: GetchuPreviewViewModel = hiltViewModel()
    GetchuPreviewScreen(
        onBack = onBack,
        onNavigateToDetail = onNavigateToDetail,
        viewModel = viewModel,
    )
}

@Composable
fun GetchuPreviewDetailRouteScreen(
    route: GetchuPreviewDetailRoute,
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToVideoUrl: (String) -> Unit,
) {
    val viewModel: GetchuPreviewViewModel = hiltViewModel()
    GetchuPreviewDetailScreen(
        id = route.id,
        onBack = onBack,
        onNavigateToDetail = onNavigateToDetail,
        onNavigateToVideoUrl = onNavigateToVideoUrl,
        viewModel = viewModel,
    )
}
