package com.yenaly.han1meviewer.sites

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.SiteCategory

/**
 * Everything the shared app code needs to know about a site that is plain data.
 *
 * A new site declares ONE descriptor (see `CosplayPornTubeDescriptor`) and contributes it from its
 * own Hilt module with `@Provides @IntoSet`. [SiteRegistry] then answers the lookups that used to be
 * a `when (siteType)` branch or a `listOf(SiteType...)` entry in a dozen shared files.
 *
 * What the site does (navigation, drawer, deep links, network, history, downloads) lives in
 * [behavior]; see [SiteBehavior]. add.md lists what a new site still has to register by hand.
 */
data class SiteDescriptor(
    val siteType: SiteType,
    /** Name shown in menus, dialogs, download groups. */
    val displayName: String,
    val category: SiteCategory,
    @DrawableRes val logoRes: Int,
    @StringRes val descriptionRes: Int,
    val accentColor: Color,
    /** Default base URLs; the first one is the primary mirror. */
    val defaultUrls: List<String>,
    val trailingSlash: Boolean = false,
    val cloudflareFronted: Boolean = false,
    /** Key into the shared mirror catalog, `null` for sites without a hub entry. */
    val catalogKey: String? = null,
    /** Folder name under Downloads/Videos. Never change it later: it is the on-disk contract. */
    val downloadFolder: String = displayName.filter { it.isLetterOrDigit() },
    /** Prefix of history/check-in codes (`<key>:<code>`). Never change it later. */
    val checkInKey: String = siteType.name.lowercase(),
    /** Name used for the site's download group; defaults to [displayName]. */
    val downloadGroupName: String = displayName,
    /** Shows the Pages (or My Subscription) bottom tab. */
    val supportsSubscriptions: Boolean = false,
    /** With [supportsSubscriptions]: label the tab "Pages" instead of "My Subscription". */
    val usesPagesTab: Boolean = false,
    /** Site appears in Settings > Player as a site with its own player options. */
    val playerSettings: Boolean = true,
    val gridColumnsSetting: Boolean = true,
    val cardDetailSetting: Boolean = true,
    /** Image retry/fade options (sites that show cover or photo thumbnails). */
    val imageSetting: Boolean = true,
    val imageCardSetting: Boolean = false,
    val shortsCardSetting: Boolean = false,
    /** Long-press on a card offers "add to playlist". */
    val playlistLongPress: Boolean = true,
    /** What the site does (navigation, history, downloads, ...); see [SiteBehavior]. */
    val behavior: SiteBehavior = SiteBehavior(),
)
