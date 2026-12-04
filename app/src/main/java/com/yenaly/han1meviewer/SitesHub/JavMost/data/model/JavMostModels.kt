package com.yenaly.han1meviewer.SitesHub.JavMost.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class JavMostListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class JavMostLink(val title: String, val type: String, val group: String)

data class JavMostServer(
    val name: String,
    val group: String,
    val part: String,
    val code: String,
    val code2: String,
    val code3: String,
)

data class JavMostDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val release: String,
    val stars: List<JavMostLink>,
    val genres: List<JavMostLink>,
    val makers: List<JavMostLink>,
    val directors: List<JavMostLink>,
    val servers: List<JavMostServer>,
    val playerValue: String,
    val playerEndpoint: String,
    val related: List<HanimeInfo>,
)

data class JavMostStream(
    val url: String,
    val label: String,

    val referer: String,

    val height: Int = 0,
)
