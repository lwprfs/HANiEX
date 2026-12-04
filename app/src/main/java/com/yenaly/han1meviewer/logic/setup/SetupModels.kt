package com.yenaly.han1meviewer.logic.setup

import androidx.annotation.StringRes
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.UiDensity
import com.yenaly.han1meviewer.UiStyle
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys

enum class SetupStep(@StringRes val titleRes: Int) {
    WELCOME(R.string.setup_step_welcome),
    BACKUP(R.string.setup_step_backup),
    WEBSITES(R.string.setup_step_websites),
    STORAGE(R.string.setup_step_storage),
    APPEARANCE(R.string.setup_step_appearance),
    SECURITY(R.string.setup_step_security),
    REVIEW(R.string.setup_step_review);

    val isOptional: Boolean get() = this != WELCOME && this != REVIEW
}

data class WebsiteDraft(
    val disabled: Set<SiteType>,
    val defaultSite: SiteType,
)

data class StorageDraft(
    val useCustom: Boolean,
    val treeUri: String?,
)

data class AppearanceDraft(
    val darkMode: String,
    val themeColor: String,
    val uiStyle: UiStyle,
    val fontScale: AppFontScale,
    val uiDensity: UiDensity,
    val animationsEnabled: Boolean,
)

data class SecurityDraft(
    val appLock: Boolean,
    val lockTimeoutSeconds: Int,
    val screenshotProtection: Boolean,
    val launcherAlias: String,
)

object AppLockTimeout {
    const val ON_START_ONLY = -1

    val options = listOf(ON_START_ONLY, 60, 300, 900)
}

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

        fun presentIn(settingsKeys: Set<String>): Set<SettingsGroup> =
            settingsKeys.mapTo(linkedSetOf()) { of(it) }
                .let { found -> entries.filterTo(linkedSetOf()) { it in found } }
    }
}
