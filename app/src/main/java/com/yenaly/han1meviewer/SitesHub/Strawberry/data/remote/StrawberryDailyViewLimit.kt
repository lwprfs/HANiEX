package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import org.jsoup.Jsoup

@Singleton
class StrawberryDailyViewLimit @Inject constructor() {
    private val dailyLimitPattern = Regex("\\b15\\s+views?\\s+per\\s+day\\b", RegexOption.IGNORE_CASE)

    fun isLimitPage(html: String): Boolean {
        if (html.isBlank()) return false
        val text = Jsoup.parse(html).text().replace(Regex("\\s+"), " ").trim()
        return dailyLimitPattern.containsMatchIn(text) &&
            (text.contains("limit for videoes category", ignoreCase = true) ||
             text.contains("limit for videos category", ignoreCase = true) ||
             text.contains("views per day", ignoreCase = true))
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryDailyViewLimit = SiteObjectsEntryPoint.get(applicationContext).strawberryDailyViewLimit()
    }
}

class StrawberryDailyViewLimitException : IllegalStateException(
    "Daily video-view limit reached (15 views per day). Strawberry is not allowing more videos to load today. Try again after the daily limit resets."
)
