package com.yenaly.han1meviewer.SitesHub.AzNude.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class AzNudeListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class AzNudeLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

/** A tag from the site's mega menu. */
data class AzNudeCategory(
    val name: String,
    val path: String,
    val count: String,
    val coverUrl: String,
)

data class AzNudeSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class AzNudeDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val likePercent: String,
    val description: String,
    val movie: AzNudeLink?,
    val celebs: List<AzNudeLink>,
    val tags: List<AzNudeLink>,
    val mirrors: List<AzNudeLink>,
    val sources: List<AzNudeSource>,
    val related: List<HanimeInfo>,
)
