package com.yenaly.han1meviewer.base

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.preference.PreferenceManager
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.util.findActivityOrNull
import java.util.Locale

object AppLocale {

    val preferredLanguage: Locale
        get() = LocaleList.getDefault()[0]

    fun localeFor(language: String): Locale? = when (language) {
        "zh-rCN" -> Locale.SIMPLIFIED_CHINESE
        "zh" -> Locale.TRADITIONAL_CHINESE
        "en" -> Locale.ENGLISH
        "ja" -> Locale.JAPANESE
        else -> null
    }

    fun wrap(context: Context): Context {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val lang = prefs.getString(SettingsPreferenceKeys.APP_LANGUAGE, "system") ?: "system"

        val newLocale = localeFor(lang) ?: systemLocale()

        Locale.setDefault(newLocale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(newLocale)

        val fontScalePref = AppFontScale.fromKey(
            prefs.getString(SettingsPreferenceKeys.APP_FONT_SCALE, AppFontScale.DEFAULT.key)
        )
        config.fontScale = AppFontScale.resolve(config.fontScale, fontScalePref)

        AppDisplayDensity.applyTo(
            config = config,
            metrics = context.resources.displayMetrics,
            displayWidthPx = displayRealWidthPx(),
            enabled = prefs.getBoolean(
                SettingsPreferenceKeys.IGNORE_SYSTEM_DISPLAY_SIZE,
                AppDisplayDensity.DEFAULT_ENABLED,
            ),
        )

        return context.createConfigurationContext(config)
    }

    fun wrapForRuntime(context: Context): Context {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val language = prefs.getString(SettingsPreferenceKeys.APP_LANGUAGE, "system") ?: "system"
        val fontScalePref = AppFontScale.fromKey(
            prefs.getString(SettingsPreferenceKeys.APP_FONT_SCALE, AppFontScale.DEFAULT.key)
        )
        val systemConfig = Resources.getSystem().configuration
        val config = Configuration(systemConfig)

        config.uiMode = context.resources.configuration.uiMode
        config.setLocale(localeFor(language) ?: systemLocale())
        config.fontScale = AppFontScale.resolve(systemConfig.fontScale, fontScalePref)

        AppDisplayDensity.applyTo(
            config = config,
            metrics = Resources.getSystem().displayMetrics,
            displayWidthPx = displayRealWidthPx(),
            enabled = prefs.getBoolean(
                SettingsPreferenceKeys.IGNORE_SYSTEM_DISPLAY_SIZE,
                AppDisplayDensity.DEFAULT_ENABLED,
            ),
        )
        return context.applicationContext.createConfigurationContext(config)
    }

    fun configurationContext(base: Context, configurationContext: Context): Context =
        ConfigurationContextWrapper(base, configurationContext)

    @Suppress("DEPRECATION")
    fun applyRuntimeConfiguration(context: Context) {
        val activity = context.findActivityOrNull<Activity>() ?: return
        val runtime = wrapForRuntime(activity)
        activity.resources.updateConfiguration(
            runtime.resources.configuration,
            runtime.resources.displayMetrics,
        )
    }

    fun applyAppLanguage(language: String) {
        AppCompatDelegate.setApplicationLocales(localesFor(language))
        Locale.setDefault(localeFor(language) ?: systemLocale())
    }

    fun syncApplicationLocales(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val language = prefs.getString(SettingsPreferenceKeys.APP_LANGUAGE, "system") ?: "system"
        val desired = localesFor(language)
        if (AppCompatDelegate.getApplicationLocales() != desired) {
            AppCompatDelegate.setApplicationLocales(desired)
        }
        Locale.setDefault(localeFor(language) ?: systemLocale())
    }

    fun syncDefaultLocale(configuration: Configuration) {
        val requested = AppCompatDelegate.getApplicationLocales()
        val locale = when {
            !requested.isEmpty -> requested.get(0)
            !configuration.locales.isEmpty -> configuration.locales[0]
            else -> return
        } ?: return
        Locale.setDefault(locale)
    }

    private fun localesFor(language: String): LocaleListCompat {
        val locale = localeFor(language)
        return if (locale == null) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(locale.toLanguageTag())
        }
    }

    private fun systemLocale(): Locale {
        val locales = Resources.getSystem().configuration.locales
        return if (locales.isEmpty) Locale.getDefault() else locales[0]
    }

    private class ConfigurationContextWrapper(
        base: Context,
        private val localized: Context,
    ) : ContextWrapper(base) {

        override fun getResources(): Resources = localized.resources

        override fun getAssets(): AssetManager = localized.assets
    }
}
