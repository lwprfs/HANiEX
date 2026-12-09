package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class BestBondageVideosListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class BestBondageVideosLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

data class BestBondageVideosSource(
    val label: String,
    val url: String,
    val height: Int,

    val referer: String = "",
)

data class BestBondageVideosDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val description: String,
    val views: String,
    val categories: List<BestBondageVideosLink>,
    val tags: List<BestBondageVideosLink>,

    val embeds: List<String>,

    val mirrors: List<BestBondageVideosLink>,
    val sources: List<BestBondageVideosSource>,
    val related: List<HanimeInfo>,
)
