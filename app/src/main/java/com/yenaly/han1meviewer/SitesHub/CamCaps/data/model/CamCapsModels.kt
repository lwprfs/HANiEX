package com.yenaly.han1meviewer.SitesHub.CamCaps.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class CamCapsListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class CamCapsLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

/** One category card (name, `/videos/<slug>` path, video count, cover). */
data class CamCapsCategory(
    val name: String,
    val path: String,
    val count: String,
    val coverUrl: String,
)

data class CamCapsSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class CamCapsDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val likePercent: String,
    val description: String,
    val uploader: CamCapsLink?,
    val categories: List<CamCapsLink>,
    val tags: List<CamCapsLink>,
    val embeds: List<String>,
    val mirrors: List<CamCapsLink>,
    val sources: List<CamCapsSource>,
    val related: List<HanimeInfo>,
)
