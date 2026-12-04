package com.yenaly.han1meviewer.logic.setup

import androidx.annotation.StringRes
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.UiDensity
import com.yenaly.han1meviewer.UiStyle
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys

/** Steps of the first-time setup wizard, in display order. */
enum class SetupStep(@StringRes val titleRes: Int) {
    WELCOME(R.string.setup_step_welcome),
    BACKUP(R.string.setup_step_backup),
    WEBSITES(R.string.setup_step_websites),
    STORAGE(R.string.setup_step_storage),
    APPEARANCE(R.string.setup_step_appearance),
    SECURITY(R.string.setup_step_security),
    REVIEW(R.string.setup_step_review);

    /** Every step except the welcome and review screens can be skipped. */
    val isOptional: Boolean get() = this != WELCOME && this != REVIEW
}

/** Websites the user wants available, plus the one HANiEX opens first. */
data class WebsiteDraft(
    val disabled: Set<SiteType>,
    val defaultSite: SiteType,
)

/** Download location choice. [treeUri] is only meaningful when [useCustom] is true. */
data class StorageDraft(
    val useCustom: Boolean,
    val treeUri: String?,
)

data class AppearanceDraft(
    /** One of `follow_system`, `always_off`, `always_on` (same values the settings screen uses). */
    val darkMode: String,
    val themeColor: String,
    val uiStyle: UiStyle,
    val fontScale: AppFontScale,
    val uiDensity: UiDensity,
    val animationsEnabled: Boolean,
)

/**
 * @property appLock only ever true after the device authentication was verified in the wizard,
 * or when it was already enabled before the wizard ran.
 */
data class SecurityDraft(
    val appLock: Boolean,
    val lockTimeoutSeconds: Int,
    val screenshotProtection: Boolean,
    val launcherAlias: String,
)

object AppLockTimeout {
    /** Ask only when the app starts (the behaviour before the wizard existed). */
    const val ON_START_ONLY = -1

    val options = listOf(ON_START_ONLY, 60, 300, 900)
}

/**
 * Groups of settings inside a backup, so that e.g. only the appearance or only the website
 * preferences can be restored instead of the whole settings section.
 */
enum class SettingsGroup(@StringRes val labelRes: Int) {
    APPEARANCE(R.string.setup_group_appearance),
    WEBSITES(R.string.setup_group_websites),
    SECURITY(R.string.setup_group_security),
    OTHER(R.string.setup_group_other);

    companion object {
        private val appearanceKeys = setOf(
            SettingsPreferenceKeys.USE_DARK_MODE,
            SettingsPreferenceKeys.THEME_COLOR,
            SettingsPreferenceKeys.PURE_BLACK_DARK_MODE,
            SettingsPreferenceKeys.APP_LANGUAGE,
            SettingsPreferenceKeys.APP_FONT_SCALE,
            SettingsPreferenceKeys.IGNORE_SYSTEM_DISPLAY_SIZE,
            SettingsPreferenceKeys.UI_STYLE,
            SettingsPreferenceKeys.UI_DENSITY,
            SettingsPreferenceKeys.UI_ANIMATIONS,
        )

        // Same literals Preferences.kt uses for the site registry and its visibility.
        private val websiteKeys = setOf(
            "site_type",
            "disabled_sites",
            "pinned_sites",
            "confirm_site_switch",
        )

        private val securityKeys = setOf(
            SettingsPreferenceKeys.USE_LOCK_SCREEN,
            SettingsPreferenceKeys.APP_LOCK_TIMEOUT,
            SettingsPreferenceKeys.HIDE_APP_PREVIEW,
            SettingsPreferenceKeys.FAKE_LAUNCHER_ICON,
        )

        fun of(key: String): SettingsGroup = when (key) {
            in appearanceKeys -> APPEARANCE
            in websiteKeys -> WEBSITES
            in securityKeys -> SECURITY
            else -> OTHER
        }

        /** The groups that actually have at least one setting in a backup. */
        fun presentIn(settingsKeys: Set<String>): Set<SettingsGroup> =
            settingsKeys.mapTo(linkedSetOf()) { of(it) }
                .let { found -> entries.filterTo(linkedSetOf()) { it in found } }
    }
}
