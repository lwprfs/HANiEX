package com.yenaly.han1meviewer.SitesHub.JavDock.data.model

import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class JavDockListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
)

data class JavDockEntity(
    val title: String,
    val coverUrl: String,
    val path: String,
    val kind: JavDockConstants.EntityKind,
    val count: String = "",
) {
    val listingPath: String
        get() = path
}

data class JavDockEntityPage(
    val items: List<JavDockEntity>,
    val nextUrl: String?,
)

data class JavDockLink(val title: String, val url: String) {

    val path: String
        get() = JavDockConstants.cleanPath(url)

    val listingPath: String
        get() = path
}

/** The data needed to ask `/api/play/` for the player URLs of a video page. */
data class JavDockPlayerInfo(
    val postId: String,
    val live: String,
)

data class JavDockStream(
    val url: String,
    val label: String,
    val referer: String,
    val height: Int = 0,
)

data class JavDockDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val displayCode: String,
    val date: String,
    val durationSeconds: Long,
    val models: List<JavDockLink>,
    val studios: List<JavDockLink>,
    val categories: List<JavDockLink>,
    val tags: List<JavDockLink>,
    val player: JavDockPlayerInfo?,
    val related: List<HanimeInfo>,
)
