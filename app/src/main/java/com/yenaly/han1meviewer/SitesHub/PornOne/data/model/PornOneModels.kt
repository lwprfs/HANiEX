package com.yenaly.han1meviewer.SitesHub.PornOne.data.model

import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class PornOneListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
)

data class PornOneEntity(
    val title: String,
    val coverUrl: String,
    val path: String,
    val kind: PornOneConstants.EntityKind,
) {
    val listingPath: String
        get() = PornOneConstants.listingPathFor(path)
}

data class PornOneEntityPage(
    val items: List<PornOneEntity>,
    val nextUrl: String?,
)

data class PornOneLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }

    val listingPath: String
        get() = PornOneConstants.listingPathFor(path)
}

data class PornOneSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class PornOneDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val models: List<PornOneLink>,
    val uploaders: List<PornOneLink>,
    val categories: List<PornOneLink>,
    val tags: List<PornOneLink>,
    val description: String,
    val sources: List<PornOneSource>,
    val related: List<HanimeInfo>,
)

data class PornOneShort(
    val id: String,
    val title: String,
    val videoUrl: String,
    val coverUrl: String,
    val pageUrl: String,
    val user: String,
    val avatarUrl: String,
    val durationSeconds: Int,
)
