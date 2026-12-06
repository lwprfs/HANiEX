package com.yenaly.han1meviewer.SitesHub.JavGuru.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class JavGuruListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

/** A browsable entity on the site: [type] is the URL folder (actress, actor, maker, ...), [group] its slug. */
data class JavGuruLink(val title: String, val type: String, val group: String)

/** One "STREAM xx" button; [iframeUrl] is the decoded `/searcho/?xd=...` URL. */
data class JavGuruServer(val name: String, val iframeUrl: String)

data class JavGuruDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val javCode: String,
    val release: String,
    val posted: String,
    val views: String,
    val likes: String,
    val actresses: List<JavGuruLink>,
    val actors: List<JavGuruLink>,
    val makers: List<JavGuruLink>,
    val labels: List<JavGuruLink>,
    val directors: List<JavGuruLink>,
    val categories: List<JavGuruLink>,
    val tags: List<JavGuruLink>,
    val servers: List<JavGuruServer>,
    val related: List<HanimeInfo>,
)

data class JavGuruStream(
    val url: String,
    val label: String,

    val referer: String,

    val height: Int = 0,
)
