package com.yenaly.han1meviewer.sites

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.SiteCategory

data class SiteDescriptor(
    val siteType: SiteType,
    val displayName: String,
    val category: SiteCategory,
    @DrawableRes val logoRes: Int,
    @StringRes val descriptionRes: Int,
    val accentColor: Color,
    val defaultUrls: List<String>,
    val trailingSlash: Boolean = false,
    val cloudflareFronted: Boolean = false,
    val catalogKey: String? = null,
    val downloadFolder: String = displayName.filter { it.isLetterOrDigit() },
    val checkInKey: String = siteType.name.lowercase(),
    val downloadGroupName: String = displayName,
    val supportsSubscriptions: Boolean = false,
    val usesPagesTab: Boolean = false,
    val playerSettings: Boolean = true,
    val gridColumnsSetting: Boolean = true,
    val cardDetailSetting: Boolean = true,
    val imageSetting: Boolean = true,
    val imageCardSetting: Boolean = false,
    val shortsCardSetting: Boolean = false,
    val playlistLongPress: Boolean = true,
    val behavior: SiteBehavior = SiteBehavior(),
)
