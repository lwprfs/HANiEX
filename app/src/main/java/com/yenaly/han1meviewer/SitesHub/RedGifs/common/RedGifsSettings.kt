package com.yenaly.han1meviewer.SitesHub.RedGifs.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object RedGifsSettings {

    private const val KEY_QUALITY = "redgifs_quality"
    private const val KEY_VERIFIED_ONLY = "redgifs_verified_only"
    private const val KEY_IMAGE_INTERVAL = "redgifs_image_interval_seconds"

    const val IMAGE_INTERVAL_DEFAULT = 5
    const val IMAGE_INTERVAL_MAX = 30

    const val QUALITY_HD = "hd"
    const val QUALITY_SD = "sd"

    private val sp get() = SettingsStore.preferences

    var quality: String
        get() = sp.getString(KEY_QUALITY, null)?.takeIf { it == QUALITY_SD } ?: QUALITY_HD
        set(value) = sp.edit().putString(KEY_QUALITY, value).apply()

    var verifiedOnly: Boolean
        get() = sp.getBoolean(KEY_VERIFIED_ONLY, true)
        set(value) = sp.edit().putBoolean(KEY_VERIFIED_ONLY, value).apply()

    /** Seconds before the image viewer moves to the next image of the same post; 0 turns it off. */
    var imageIntervalSeconds: Int
        get() = sp.getInt(KEY_IMAGE_INTERVAL, IMAGE_INTERVAL_DEFAULT).coerceIn(0, IMAGE_INTERVAL_MAX)
        set(value) = sp.edit().putInt(KEY_IMAGE_INTERVAL, value.coerceIn(0, IMAGE_INTERVAL_MAX)).apply()

    fun resetToDefaults() {
        sp.edit().remove(KEY_QUALITY).remove(KEY_VERIFIED_ONLY).remove(KEY_IMAGE_INTERVAL).apply()
    }
}
