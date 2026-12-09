package com.yenaly.han1meviewer.SitesHub.Balbums.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class BalbumsListPage(
    val items: List<HanimeInfo>,

    /** Next listing page, `null` when there is none (live and top lists are one page). */
    val nextUrl: String?,

    val heading: String? = null,
)

enum class BalbumsFileKind { IMAGE, VIDEO, AUDIO, FILE }

/** One file row of a bunkr album page. */
data class BalbumsFile(
    /** Slug used in `/f/<slug>`. */
    val slug: String,
    val name: String,
    val sizeText: String,
    val kind: BalbumsFileKind,
    val thumbUrl: String,
    val dateText: String,
)

data class BalbumsAlbumPage(
    val code: String,
    val title: String,
    val pageUrl: String,
    val coverUrl: String,
    /** Total files of the album (all pages), when the page says so. */
    val fileCount: Int?,
    val sizeText: String?,
    val page: Int,
    val totalPages: Int,
    val files: List<BalbumsFile>,
)

/** What a bunkr file page tells us, before the CDN link is signed. */
data class BalbumsFilePage(
    val slug: String,
    val name: String,
    val sizeText: String,
    val kind: BalbumsFileKind,
    /** CDN link without token (`jsCDN` of the page), `null` for files that cannot be streamed. */
    val cdnUrl: String?,
    val mime: String?,
    val posterUrl: String?,
    val albumCode: String?,
    val downloadUrl: String?,
)

/** A file ready to play, show or download: [url] already carries its CDN token. */
data class BalbumsMedia(
    val slug: String,
    val name: String,
    val sizeText: String,
    val kind: BalbumsFileKind,
    val url: String,
    val mime: String?,
    val posterUrl: String?,
    val pageUrl: String,
    val albumCode: String?,
    /** Epoch millis when the CDN token stops working. */
    val expiresAtMs: Long,
)
