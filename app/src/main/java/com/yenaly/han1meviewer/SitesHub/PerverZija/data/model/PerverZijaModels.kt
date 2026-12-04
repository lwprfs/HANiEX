package com.yenaly.han1meviewer.SitesHub.PerverZija.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class PerverZijaListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class PerverZijaEntity(
    val name: String,

    /** Site path, e.g. `/studio/adulttime`. */
    val path: String,
    val imageUrl: String,
    val subtitle: String,
)

data class PerverZijaEntityPage(
    val items: List<PerverZijaEntity>,
    val hasNext: Boolean,
)

data class PerverZijaLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

/** One playable stream (a single file or one HLS rendition) plus the headers it needs. */
data class PerverZijaStream(
    val label: String,
    val url: String,
    val referer: String,
    val height: Int = 0,
)

data class PerverZijaDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val description: String,
    val date: String,
    val durationSeconds: Long,
    /** URL of the embedded player iframe (xtremestream), or empty when none was found. */
    val playerUrl: String,
    val studios: List<PerverZijaLink>,
    val stars: List<PerverZijaLink>,
    val tags: List<PerverZijaLink>,
    val related: List<HanimeInfo>,
)
