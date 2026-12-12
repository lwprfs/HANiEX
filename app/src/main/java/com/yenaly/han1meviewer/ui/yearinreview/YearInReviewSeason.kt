package com.yenaly.han1meviewer.ui.yearinreview

import java.time.LocalDate

object YearInReviewSeason {
    private const val START_MONTH = 12
    private const val START_DAY = 25
    private const val END_MONTH = 1
    private const val END_DAY = 31

    fun isSeason(today: LocalDate): Boolean =
        (today.monthValue == START_MONTH && today.dayOfMonth >= START_DAY) ||
                (today.monthValue == END_MONTH && today.dayOfMonth <= END_DAY)

    fun defaultReportYear(today: LocalDate): Int = when {
        today.monthValue == START_MONTH && today.dayOfMonth >= START_DAY -> today.year
        today.monthValue == END_MONTH -> today.year - 1
        today.monthValue > START_MONTH -> today.year
        else -> today.year - 1
    }
}
