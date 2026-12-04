package com.yenaly.han1meviewer.SitesHub.JavMost.common

import com.yenaly.han1meviewer.logic.prefs.SettingsStore

object JavMostSettings {

    private const val KEY_QUALITY = "javmost_pref_quality"
    private const val KEY_FALLBACK = "javmost_auto_fallback"
    private const val KEY_SUB_SOURCE = "javmost_subtitle_source"
    private const val KEY_SUB_LANGUAGE = "javmost_subtitlecat_language"
    private const val KEY_SUB_TRANSLATE = "javmost_subtitlecat_translate"

    private val sp get() = SettingsStore.preferences

    var preferredQuality: String
        get() = sp.getString(KEY_QUALITY, null)
            ?.takeIf { it in JavMostConstants.QUALITIES } ?: JavMostConstants.DEFAULT_QUALITY
        set(value) {
            sp.edit().putString(KEY_QUALITY, value).apply()
        }

    var autoFallback: Boolean
        get() = sp.getBoolean(KEY_FALLBACK, true)
        set(value) {
            sp.edit().putBoolean(KEY_FALLBACK, value).apply()
        }

    var subtitleSource: String
        get() = sp.getString(KEY_SUB_SOURCE, null)?.takeIf { it == "subtitlecat" || it == "subdog" }
            ?: "subtitlecat"
        set(value) {
            sp.edit().putString(KEY_SUB_SOURCE, value).apply()
        }

    var subtitleLanguage: String
        get() = sp.getString(KEY_SUB_LANGUAGE, null) ?: "en"
        set(value) {
            sp.edit().putString(KEY_SUB_LANGUAGE, value).apply()
        }

    var subtitleTranslate: Boolean
        get() = sp.getBoolean(KEY_SUB_TRANSLATE, true)
        set(value) {
            sp.edit().putBoolean(KEY_SUB_TRANSLATE, value).apply()
        }

    fun resetToDefaults() {
        sp.edit()
            .remove(KEY_QUALITY)
            .remove(KEY_FALLBACK)
            .remove(KEY_SUB_SOURCE)
            .remove(KEY_SUB_LANGUAGE)
            .remove(KEY_SUB_TRANSLATE)
            .apply()
    }
}
