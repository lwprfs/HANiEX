package com.yenaly.han1meviewer.ui.yearinreview

import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.ui.yearinreview.screen.YearInReviewScreen

@Composable
fun YearInReviewRouteScreen(
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onGoHome: () -> Unit,
    userName: String?,
) {
    YearInReviewScreen(
        onBack = onBack,
        onNavigateToVideo = onNavigateToVideo,
        onGoHome = onGoHome,
        userName = userName,
    )
}
