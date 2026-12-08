package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class CosplayPornTubeListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
)

data class CosplayPornTubeLink(val title: String, val url: String) {

    /** Listing path of the taxonomy page (`/category/..`, `/media/..`, `/character/..`, `/tag/..`). */
    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

data class CosplayPornTubeSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class CosplayPornTubeDetail(
    val code: String,
    val title: String,
    val description: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val media: List<CosplayPornTubeLink>,
    val characters: List<CosplayPornTubeLink>,
    val categories: List<CosplayPornTubeLink>,
    val tags: List<CosplayPornTubeLink>,
    val sources: List<CosplayPornTubeSource>,
    val related: List<HanimeInfo>,
)
