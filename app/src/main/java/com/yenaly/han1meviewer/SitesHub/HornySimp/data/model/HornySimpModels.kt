package com.yenaly.han1meviewer.SitesHub.HornySimp.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class HornySimpListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,

    val currentPage: Int? = null,

    val model: HornySimpModelHeader? = null,
)

data class HornySimpLink(
    val title: String,
    val url: String,
    val imageUrl: String = "",
) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

data class HornySimpModelHeader(
    val name: String,
    val avatarUrl: String,
    val bio: String,
)

data class HornySimpModelCard(
    val slug: String,
    val name: String,
    val avatarUrl: String,
    val videoCount: String,
)

data class HornySimpModelsPage(
    val items: List<HornySimpModelCard>,
    val hasNext: Boolean,
)

data class HornySimpEmbed(
    val server: Int,
    val url: String,
)

data class HornySimpSource(
    val label: String,
    val url: String,
    val height: Int,

    val referer: String = "",
)

data class HornySimpDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val views: String,
    val ratingPercent: Int?,
    val description: String,
    val durationSeconds: Long,
    val categories: List<HornySimpLink>,
    val tags: List<HornySimpLink>,
    val models: List<HornySimpLink>,

    val embeds: List<HornySimpEmbed>,
    val sources: List<HornySimpSource>,
    val related: List<com.yenaly.han1meviewer.logic.model.HanimeInfo>,
)
