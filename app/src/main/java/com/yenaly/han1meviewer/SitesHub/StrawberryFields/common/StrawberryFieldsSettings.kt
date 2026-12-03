package com.yenaly.han1meviewer.SitesHub.StrawberryFields.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object StrawberryFieldsSettings {

    private const val KEY_PHOTO_COLUMNS = "strawberryfields_photo_columns"
    private const val KEY_VIEWER_TAP_NEXT = "strawberryfields_viewer_tap_next"

    private val sp get() = SettingsStore.preferences

    var photoColumns: Int
        get() = sp.getInt(KEY_PHOTO_COLUMNS, StrawberryFieldsConstants.DEFAULT_PHOTO_COLUMNS)
            .takeIf { it in StrawberryFieldsConstants.PHOTO_COLUMN_OPTIONS }
            ?: StrawberryFieldsConstants.DEFAULT_PHOTO_COLUMNS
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
            .remove(KEY_PHOTO_COLUMNS)
            .remove(KEY_VIEWER_TAP_NEXT)
            .apply()
    }
}
