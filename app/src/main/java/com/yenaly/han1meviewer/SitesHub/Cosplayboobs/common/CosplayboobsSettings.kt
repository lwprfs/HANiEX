package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object CosplayboobsSettings {

    private const val KEY_QUALITY = "cosplayboobs_pref_quality"
    private const val KEY_PHOTO_COLUMNS = "cosplayboobs_photo_columns"
    private const val KEY_VIEWER_TAP_NEXT = "cosplayboobs_viewer_tap_next"

    private val sp get() = SettingsStore.preferences

    var preferredQuality: String
        get() = sp.getString(KEY_QUALITY, null)
            ?.takeIf { it in CosplayboobsConstants.QUALITIES } ?: CosplayboobsConstants.DEFAULT_QUALITY
        set(value) {
            sp.edit().putString(KEY_QUALITY, value).apply()
        }

    var photoColumns: Int
        get() = sp.getInt(KEY_PHOTO_COLUMNS, CosplayboobsConstants.DEFAULT_PHOTO_COLUMNS)
            .takeIf { it in CosplayboobsConstants.PHOTO_COLUMN_OPTIONS }
            ?: CosplayboobsConstants.DEFAULT_PHOTO_COLUMNS
        set(value) {
            sp.edit().putInt(KEY_PHOTO_COLUMNS, value).apply()
        }

    var viewerTapToFlip: Boolean
        get() = sp.getBoolean(KEY_VIEWER_TAP_NEXT, true)
        set(value) {
            sp.edit().putBoolean(KEY_VIEWER_TAP_NEXT, value).apply()
        }

    fun resetToDefaults() {
        sp.edit()
            .remove(KEY_QUALITY)
            .remove(KEY_PHOTO_COLUMNS)
            .remove(KEY_VIEWER_TAP_NEXT)
            .apply()
    }
}
