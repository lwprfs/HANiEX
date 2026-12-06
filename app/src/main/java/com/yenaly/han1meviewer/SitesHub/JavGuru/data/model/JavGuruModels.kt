package com.yenaly.han1meviewer.SitesHub.JavGuru.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class JavGuruListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class JavGuruEntity(
    val title: String,
    val type: String,
    val group: String,
    val count: String = "",
    val imageUrl: String = "",
)

data class JavGuruIndexPage(
    val items: List<JavGuruEntity>,
    val hasNext: Boolean,
)

data class JavGuruLink(val title: String, val type: String, val group: String)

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
    val comments: JavGuruComments = JavGuruComments(),
)

data class JavGuruStream(
    val url: String,
    val label: String,

    val referer: String,

    val height: Int = 0,
)

data class JavGuruComment(
    val id: String,
    val parentId: String,
    val depth: Int,
    val author: String,
    val text: String,
    val date: String,
    val replyTo: String = "",
)

data class JavGuruComments(
    val count: Int = 0,
    val items: List<JavGuruComment> = emptyList(),
    val nonceName: String = "wpdiscuz_nonce",
)
