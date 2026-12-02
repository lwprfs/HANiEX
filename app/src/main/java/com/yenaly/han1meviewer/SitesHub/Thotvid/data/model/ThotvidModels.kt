package com.yenaly.han1meviewer.SitesHub.Thotvid.data.model

import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class ThotvidListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
)

data class ThotvidEntity(
    val title: String,
    val coverUrl: String,
    val path: String,
    val kind: ThotvidConstants.EntityKind,
) {
    val listingPath: String
        get() = ThotvidConstants.listingPathFor(path)
}

data class ThotvidEntityPage(
    val items: List<ThotvidEntity>,
    val nextUrl: String?,
)

data class ThotvidLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }

    val listingPath: String
        get() = ThotvidConstants.listingPathFor(path)
}

data class ThotvidSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class ThotvidDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val models: List<ThotvidLink>,
    val categories: List<ThotvidLink>,
    val tags: List<ThotvidLink>,
    val sources: List<ThotvidSource>,
    val related: List<HanimeInfo>,
)
