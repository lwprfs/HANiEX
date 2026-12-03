package com.yenaly.han1meviewer

import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import android.content.Context
import android.content.SharedPreferences
import com.yenaly.han1meviewer.base.AppDisplayDensity
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppearanceState(
    val darkMode: String,
    val themeColor: String,
    val pureBlack: Boolean,
    val language: String,
    val fontScale: AppFontScale,
    val ignoreSystemDisplaySize: Boolean,
) {
    companion object {
        val Default = AppearanceState(
            darkMode = "always_off",
            themeColor = ThemeColorPreset.DEFAULT.key,
            pureBlack = false,
            language = "system",
            fontScale = AppFontScale.DEFAULT,
            ignoreSystemDisplaySize = AppDisplayDensity.DEFAULT_ENABLED,
        )
    }
}

object AppearancePreferences {

    private val keys = setOf(
        SettingsPreferenceKeys.USE_DARK_MODE,
        SettingsPreferenceKeys.THEME_COLOR,
        SettingsPreferenceKeys.PURE_BLACK_DARK_MODE,
        SettingsPreferenceKeys.APP_LANGUAGE,
        SettingsPreferenceKeys.APP_FONT_SCALE,
        SettingsPreferenceKeys.IGNORE_SYSTEM_DISPLAY_SIZE,
    )

    private lateinit var prefs: SharedPreferences

    private val _state = MutableStateFlow(AppearanceState.Default)
    val state: StateFlow<AppearanceState> = _state.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in keys) {
            _state.value = read(prefs)
        }
    }

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = SettingsStore.sharedPreferencesFor(context.applicationContext)
        _state.value = read(prefs)
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun read(prefs: SharedPreferences): AppearanceState = AppearanceState(
        darkMode = prefs.getString(SettingsPreferenceKeys.USE_DARK_MODE, "always_off")
            ?: "always_off",
        themeColor = prefs.getString(
            SettingsPreferenceKeys.THEME_COLOR,
            ThemeColorPreset.DEFAULT.key
        ) ?: ThemeColorPreset.DEFAULT.key,
        pureBlack = prefs.getBoolean(SettingsPreferenceKeys.PURE_BLACK_DARK_MODE, false),
        language = prefs.getString(SettingsPreferenceKeys.APP_LANGUAGE, "system") ?: "system",
        fontScale = AppFontScale.fromKey(
            prefs.getString(SettingsPreferenceKeys.APP_FONT_SCALE, AppFontScale.DEFAULT.key)
        ),
        ignoreSystemDisplaySize = prefs.getBoolean(
            SettingsPreferenceKeys.IGNORE_SYSTEM_DISPLAY_SIZE,
            AppDisplayDensity.DEFAULT_ENABLED
        ),
    )
}
