package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class CandidShinyListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class CandidShinyLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

/** One category card (name, `/slug/` path, video count, cover). */
data class CandidShinyCategory(
    val name: String,
    val path: String,
    val count: String,
    val coverUrl: String,
)

data class CandidShinySource(
    val label: String,
    val url: String,
    val height: Int,

    val referer: String = "",
)

data class CandidShinyDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val categories: List<CandidShinyLink>,
    val tags: List<CandidShinyLink>,

    val embeds: List<String>,

    val mirrors: List<CandidShinyLink>,
    val sources: List<CandidShinySource>,
    val related: List<HanimeInfo>,
)
