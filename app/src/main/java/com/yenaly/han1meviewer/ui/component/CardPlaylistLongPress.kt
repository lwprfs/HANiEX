package com.yenaly.han1meviewer.ui.component

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.local.LocalPlaylistItem
import com.yenaly.han1meviewer.logic.local.LocalPlaylistStore
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.screen.library.LocalPlaylistPickerDialog

object CardPlaylistPrefs {

    const val ASK = "ask"
    const val OFF = "off"

    const val FOLLOW_GLOBAL = "global"

    val sites: Set<SiteType>
        get() = builtInSites +
            com.yenaly.han1meviewer.sites.SiteRegistry.sitesWhere { it.playlistLongPress }

    private val builtInSites: Set<SiteType> = setOf(
        SiteType.MISSAV,
        SiteType.HENTAIMAMA,
        SiteType.ROUVIDEO,
        SiteType.SUPJAV,
        SiteType.COSPLAYTELE,
        SiteType.COSPLAYBOOBS,
        SiteType.STRAWBERRYFIELDS,
        SiteType.COSER,
        SiteType.FULLVIDEOS,
        SiteType.FUCKINGSESSION,
        SiteType.HORNYSIMP,
        SiteType.WUMAOBI,
        SiteType.XXXTUBE,
        SiteType.THOTVID,
        SiteType.JAVMOST,
        SiteType.PERVERZIJA,
        SiteType.JAVDOCK,
        SiteType.JAVGURU,
        SiteType.COOMER,
        SiteType.BUONDUA,
        SiteType.BLINKGIRL,
    )

    private fun siteKey(site: SiteType) = "${SettingsPreferenceKeys.CARD_LONG_PRESS_PLAYLIST}_${site.name}"

    fun global(): String =
        Preferences.preferenceSp.getString(SettingsPreferenceKeys.CARD_LONG_PRESS_PLAYLIST, ASK) ?: ASK

    fun setGlobal(value: String) {
        Preferences.preferenceSp.edit().putString(SettingsPreferenceKeys.CARD_LONG_PRESS_PLAYLIST, value).apply()
    }

    fun siteOverride(site: SiteType): String =
        Preferences.preferenceSp.getString(siteKey(site), FOLLOW_GLOBAL) ?: FOLLOW_GLOBAL

    fun setSite(site: SiteType, value: String) {
        Preferences.preferenceSp.edit().putString(siteKey(site), value).apply()
    }

    fun resetSite(site: SiteType) {
        Preferences.preferenceSp.edit().remove(siteKey(site)).apply()
    }

    fun effective(site: SiteType): String =
        siteOverride(site).takeIf { it != FOLLOW_GLOBAL } ?: global()
}

@Composable
fun rememberPlaylistLongPress(
    site: SiteType?,
    videoCode: String?,
    title: String,
    coverUrl: Any?,
    webUrl: String? = null,
): (() -> Unit)? {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var pickerItem by remember { mutableStateOf<LocalPlaylistItem?>(null) }
    pickerItem?.let { item ->
        LocalPlaylistPickerDialog(item = item, onDismiss = { pickerItem = null })
    }

    if (LocalInspectionMode.current || site == null || videoCode.isNullOrBlank()) return null
    if (site !in CardPlaylistPrefs.sites || !LocalPlaylistStore.instance().usesLocalPlaylists(site)) return null
    if (CardPlaylistPrefs.effective(site) == CardPlaylistPrefs.OFF) return null

    return {
        val mode = CardPlaylistPrefs.effective(site)
        if (mode != CardPlaylistPrefs.OFF) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val item = LocalPlaylistItem(
                site = site.name,
                videoCode = videoCode,
                title = title,
                coverUrl = coverUrl as? String,
                webUrl = webUrl,
            )
            val target = LocalPlaylistStore.instance().playlists.value.firstOrNull { it.id == mode }
            if (mode == CardPlaylistPrefs.ASK || target == null) {
                pickerItem = item
            } else {
                val already = target.items.any { it.key == item.key }
                if (!already) LocalPlaylistStore.instance().add(target.id, item)
                val message = context.getString(
                    if (already) R.string.card_playlist_already_in else R.string.card_playlist_added_to,
                    target.name,
                )
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun playlistChoiceOptions(withFollowGlobal: Boolean): List<Pair<String, String>> {
    val playlists by LocalPlaylistStore.instance().playlists.collectAsState()
    val ask = stringResource(R.string.card_playlist_ask) to CardPlaylistPrefs.ASK
    val off = stringResource(R.string.card_playlist_off) to CardPlaylistPrefs.OFF
    val addTo = playlists.map { stringResource(R.string.card_playlist_add_to, it.name) to it.id }
    return buildList {
        if (withFollowGlobal) add(stringResource(R.string.card_playlist_follow_app) to CardPlaylistPrefs.FOLLOW_GLOBAL)
        add(ask)
        add(off)
        addAll(addTo)
    }
}

@Composable
private fun playlistChoiceLabel(value: String): String {
    val playlists by LocalPlaylistStore.instance().playlists.collectAsState()
    return when (value) {
        CardPlaylistPrefs.ASK -> stringResource(R.string.card_playlist_ask_short)
        CardPlaylistPrefs.OFF -> stringResource(R.string.card_playlist_off)
        CardPlaylistPrefs.FOLLOW_GLOBAL -> stringResource(R.string.card_playlist_follow_app)
        else -> playlists.firstOrNull { it.id == value }?.name
            ?: stringResource(R.string.card_playlist_ask_short)
    }
}

@Composable
fun CardPlaylistGlobalSetting() {
    var value by remember { mutableStateOf(CardPlaylistPrefs.global()) }
    var showDialog by remember { mutableStateOf(false) }
    SettingNavigationItem(
        title = stringResource(R.string.card_playlist_title),
        summary = stringResource(R.string.card_playlist_summary),
        valueText = playlistChoiceLabel(value),
        iconRes = R.drawable.ic_baseline_list_24,
        onClick = { showDialog = true },
    )
    ChoiceDialog(
        visible = showDialog,
        title = stringResource(R.string.card_playlist_title),
        message = stringResource(R.string.card_playlist_message),
        options = playlistChoiceOptions(withFollowGlobal = false),
        selectedValue = value,
        onDismiss = { showDialog = false },
        onSelect = {
            CardPlaylistPrefs.setGlobal(it)
            value = it
            showDialog = false
        },
    )
}

@Composable
fun CardPlaylistSiteSetting(site: SiteType, resetTick: Int = 0) {
    var value by remember(site, resetTick) { mutableStateOf(CardPlaylistPrefs.siteOverride(site)) }
    var showDialog by remember { mutableStateOf(false) }
    SettingNavigationItem(
        title = stringResource(R.string.card_playlist_title),
        summary = stringResource(R.string.card_playlist_site_summary, CrossSiteNavigator.instance().siteLabel(site)),
        valueText = playlistChoiceLabel(value),
        iconRes = R.drawable.ic_baseline_list_24,
        onClick = { showDialog = true },
    )
    ChoiceDialog(
        visible = showDialog,
        title = stringResource(R.string.card_playlist_title),
        message = stringResource(R.string.card_playlist_message),
        options = playlistChoiceOptions(withFollowGlobal = true),
        selectedValue = value,
        onDismiss = { showDialog = false },
        onSelect = {
            CardPlaylistPrefs.setSite(site, it)
            value = it
            showDialog = false
        },
    )
}
