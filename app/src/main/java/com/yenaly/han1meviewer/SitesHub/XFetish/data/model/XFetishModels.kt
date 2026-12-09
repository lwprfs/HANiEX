package com.yenaly.han1meviewer.SitesHub.XFetish.data.model

import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class XFetishListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
)

data class XFetishEntity(
    val title: String,
    val coverUrl: String,
    val path: String,
    val kind: XFetishConstants.EntityKind,
    val countLabel: String = "",
) {
    val listingPath: String
        get() = XFetishConstants.listingPathFor(path)

    /** Album code ("<id>-<slug>") for album cards, null for models. */
    val albumCode: String?
        get() = if (kind == XFetishConstants.EntityKind.ALBUMS) XFetishConstants.albumCodeFromPath(path) else null
}

data class XFetishEntityPage(
    val items: List<XFetishEntity>,
    val nextUrl: String?,
)

data class XFetishLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }

    val listingPath: String
        get() = XFetishConstants.listingPathFor(path)
}

data class XFetishSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class XFetishDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val models: List<XFetishLink>,
    val categories: List<XFetishLink>,
    val tags: List<XFetishLink>,
    val sources: List<XFetishSource>,
    val related: List<HanimeInfo>,
)

data class XFetishAlbum(
    val code: String,
    val title: String,
    val pageUrl: String,
    val coverUrl: String,
    val imageCount: Int,
    val views: String,
    val date: String,
    val photos: List<String>,
    val thumbs: List<String>,
    val models: List<XFetishLink>,
    val tags: List<XFetishLink>,
    val related: List<XFetishEntity>,
    /** Next `from` value for the "Show more" request, or null when everything is loaded. */
    val moreFrom: Int?,
)

data class XFetishAlbumChunk(
    val photos: List<String>,
    val thumbs: List<String>,
)
