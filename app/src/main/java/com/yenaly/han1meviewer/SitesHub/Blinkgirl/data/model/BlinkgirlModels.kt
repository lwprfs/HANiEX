package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class BlinkgirlListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
    val heading: String? = null,
)

data class BlinkgirlLink(val title: String, val url: String)

data class BlinkgirlPhoto(val url: String, val index: Int)

data class BlinkgirlCategory(
    val name: String,
    val count: Int,
    val url: String,
    val group: BlinkgirlConstants.CategoryGroup,
)

data class BlinkgirlAlbumPage(
    val code: String,
    val title: String,
    val pageUrl: String,
    val coverUrl: String,
    val photoCount: Int?,
    val photos: List<BlinkgirlPhoto>,
    val categories: List<BlinkgirlLink>,
    val related: List<HanimeInfo>,
)
