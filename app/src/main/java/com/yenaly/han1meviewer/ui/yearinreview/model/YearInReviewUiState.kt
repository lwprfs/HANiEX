package com.yenaly.han1meviewer.ui.yearinreview.model

enum class YearInReviewPage {
    COVER,
    TOGETHER,
    WATCH_OVERVIEW,
    MONTHLY,
    CHRONO,
    TASTE,
    WALL,
    CHECK_IN,
    DISH,
    SEARCH,
    DOWNLOAD,
    KEYFRAME,
    PERSONA,
    FINALE,
}

fun buildYearInReviewPages(report: YearInReviewReport): List<YearInReviewPage> = buildList {
    add(YearInReviewPage.COVER)
    if (report.daysTogether > 0) add(YearInReviewPage.TOGETHER)
    if (report.watch.count > 0) {
        add(YearInReviewPage.WATCH_OVERVIEW)
        add(YearInReviewPage.MONTHLY)
    }
    if (report.chronotype != Chronotype.NONE) add(YearInReviewPage.CHRONO)
    val hasTaste = report.watch.topTags.isNotEmpty() || report.watch.topArtists.isNotEmpty() ||
            report.watch.topGenres.isNotEmpty() || report.watch.topVideos.isNotEmpty()
    if (hasTaste) add(YearInReviewPage.TASTE)
    if (report.watch.count > 0) add(YearInReviewPage.WALL)
    add(YearInReviewPage.CHECK_IN)
    if (report.sideDish != null || report.checkIn.totalFeelingChars > 0) add(YearInReviewPage.DISH)
    if (report.search.advancedCount > 0 || report.search.simpleCount > 0) add(YearInReviewPage.SEARCH)
    add(YearInReviewPage.DOWNLOAD)
    if (report.keyframe.keyframes > 0) add(YearInReviewPage.KEYFRAME)
    add(YearInReviewPage.PERSONA)
    add(YearInReviewPage.FINALE)
}

sealed interface YearInReviewUiState {
    data object Loading : YearInReviewUiState

    data class Empty(val year: Int) : YearInReviewUiState

    data class Ready(
        val report: YearInReviewReport,
        val pages: List<YearInReviewPage>,
    ) : YearInReviewUiState
}
