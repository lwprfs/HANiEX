package com.yenaly.han1meviewer.ui.screen.setup

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.AppearancePreferences
import com.yenaly.han1meviewer.HanimeApplication
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.logic.BackupInfo
import com.yenaly.han1meviewer.logic.BackupInvalidException
import com.yenaly.han1meviewer.logic.BackupManager
import com.yenaly.han1meviewer.logic.setup.AppLockTimeout
import com.yenaly.han1meviewer.logic.setup.AppearanceDraft
import com.yenaly.han1meviewer.logic.setup.SecurityDraft
import com.yenaly.han1meviewer.logic.setup.SettingsGroup
import com.yenaly.han1meviewer.logic.setup.SetupPreferences
import com.yenaly.han1meviewer.logic.setup.SetupStep
import com.yenaly.han1meviewer.logic.setup.StorageDraft
import com.yenaly.han1meviewer.logic.setup.WebsiteDraft
import com.yenaly.han1meviewer.ui.component.DefaultSiteSwitchOptions
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.util.SafFileManager
import com.yenaly.han1meviewer.util.ScreenSecurity
import com.yenaly.han1meviewer.util.ThemeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data object Reading : BackupUiState
    data class Ready(val uri: Uri, val info: BackupInfo) : BackupUiState
    data object Restoring : BackupUiState
    data class Restored(val categoryCount: Int, val storageReset: Boolean) : BackupUiState

    /** [reason] is null for a failure that is not a problem with the file itself. */
    data class Error(val reason: BackupInvalidException.Reason?) : BackupUiState
}

/** Result of [SetupViewModel.finish]. */
data class SetupFinishResult(
    val site: SiteType,
    val siteChanged: Boolean,
    val launcherSwitchFailed: Boolean,
)

/**
 * Holds every temporary selection of the first-time setup wizard.
 *
 * Nothing the user picks is written to the real preferences while navigating: the drafts live here,
 * so Back / Continue never loses a selection and an abandoned wizard changes nothing. Everything
 * is written once, in [finish]. The only exception is a backup restore, which is an explicit,
 * separately confirmed action and is followed by [reloadDrafts] so the wizard shows what was
 * restored.
 */
class SetupViewModel(
    application: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(application) {

    private val app: Application get() = getApplication()

    /** The website registry the wizard shows; the same list the in-app site switcher uses. */
    val allSites: List<SiteType> = DefaultSiteSwitchOptions.map { it.siteType }

    // ---- navigation --------------------------------------------------------------------------

    var stepIndex by mutableIntStateOf(
        (savedState.get<Int>(KEY_STEP) ?: 0).coerceIn(0, SetupStep.entries.lastIndex)
    )
        private set

    val step: SetupStep get() = SetupStep.entries[stepIndex]

    fun goTo(index: Int) {
        stepIndex = index.coerceIn(0, SetupStep.entries.lastIndex)
        savedState[KEY_STEP] = stepIndex
    }

    fun next() = goTo(stepIndex + 1)
    fun back() = goTo(stepIndex - 1)
    fun goTo(step: SetupStep) = goTo(step.ordinal)

    // ---- drafts ------------------------------------------------------------------------------

    private var initialWebsite = loadWebsites()
    private var initialStorage = loadStorage()
    private var initialAppearance = loadAppearance()
    private var initialSecurity = loadSecurity()

    var website by mutableStateOf(initialWebsite)
        private set
    var storage by mutableStateOf(initialStorage)
        private set
    var appearance by mutableStateOf(initialAppearance)
        private set
    var security by mutableStateOf(initialSecurity)
        private set

    /** The folder URI for which this wizard took a persistable permission. */
    private var takenTreeUri: String? = null

    private fun loadWebsites(): WebsiteDraft {
        val disabled = Preferences.disabledSites.filterTo(mutableSetOf()) { it in allSites }
        if (disabled.size >= allSites.size) disabled.clear()
        var default = Preferences.siteType
        if (default !in allSites || default in disabled) {
            default = allSites.first { it !in disabled }
        }
        return WebsiteDraft(disabled = disabled, defaultSite = default)
    }

    private fun loadStorage(): StorageDraft {
        val uri = Preferences.safDownloadPath
        return StorageDraft(
            useCustom = !Preferences.isUsePrivateStorage && !uri.isNullOrBlank(),
            treeUri = uri?.takeIf { it.isNotBlank() },
        )
    }

    private fun loadAppearance(): AppearanceDraft {
        val state = AppearancePreferences.state.value
        val prefs = Preferences.preferenceSp
        // Respect accessibility: if the user never chose a font size and the device is set to a
        // larger font, start from "follow system" instead of silently overriding it.
        val systemScale = Resources.getSystem().configuration.fontScale
        val fontScale =
            if (!prefs.contains(SettingsPreferenceKeys.APP_FONT_SCALE) && systemScale > 1.05f) {
                AppFontScale.System
            } else {
                state.fontScale
            }
        return AppearanceDraft(
            darkMode = state.darkMode,
            themeColor = state.themeColor.ifBlank { ThemeColorPreset.DEFAULT.key },
            uiStyle = state.uiStyle,
            fontScale = fontScale,
            uiDensity = state.uiDensity,
            animationsEnabled = state.animationsEnabled,
        )
    }

    private fun loadSecurity(): SecurityDraft {
        val prefs = Preferences.preferenceSp
        return SecurityDraft(
            appLock = prefs.getBoolean(SettingsPreferenceKeys.USE_LOCK_SCREEN, false),
            lockTimeoutSeconds = prefs.getInt(
                SettingsPreferenceKeys.APP_LOCK_TIMEOUT,
                AppLockTimeout.ON_START_ONLY,
            ),
            screenshotProtection = Preferences.hideAppPreview,
            launcherAlias = Preferences.fakeLauncherIcon,
        )
    }

    /** Re-reads the real preferences, e.g. after a backup restore changed them. */
    private fun reloadDrafts() {
        initialWebsite = loadWebsites()
        initialStorage = loadStorage()
        initialAppearance = loadAppearance()
        initialSecurity = loadSecurity()
        website = initialWebsite
        storage = initialStorage
        appearance = initialAppearance
        security = initialSecurity
    }

    /** Skipping a step means "keep defaults": that step's temporary choices are dropped. */
    fun resetStep(step: SetupStep) {
        when (step) {
            SetupStep.BACKUP -> if (backupState !is BackupUiState.Restored) backupState =
                BackupUiState.Idle

            SetupStep.WEBSITES -> website = initialWebsite
            SetupStep.STORAGE -> {
                releaseTakenUri()
                storage = initialStorage
            }

            SetupStep.APPEARANCE -> appearance = initialAppearance
            SetupStep.SECURITY -> security = initialSecurity
            SetupStep.WELCOME, SetupStep.REVIEW -> Unit
        }
    }

    // ---- websites ----------------------------------------------------------------------------

    val enabledSiteCount: Int get() = allSites.count { it !in website.disabled }

    /** @return false when the change was refused because at least one website must stay enabled. */
    fun setSiteEnabled(site: SiteType, enabled: Boolean): Boolean {
        val current = website
        if (enabled) {
            website = current.copy(disabled = current.disabled - site)
            return true
        }
        val newDisabled = current.disabled + site
        val firstEnabled = allSites.firstOrNull { it !in newDisabled } ?: return false
        website = WebsiteDraft(
            disabled = newDisabled,
            defaultSite = if (current.defaultSite == site) firstEnabled else current.defaultSite,
        )
        return true
    }

    fun selectAllSites() {
        website = website.copy(disabled = emptySet())
    }

    /** Disables everything except the default website, so one website always stays enabled. */
    fun deselectAllSites() {
        website = website.copy(disabled = allSites.toSet() - website.defaultSite)
    }

    fun setDefaultSite(site: SiteType) {
        website = WebsiteDraft(
            disabled = website.disabled - site,
            defaultSite = site,
        )
    }

    // ---- storage -----------------------------------------------------------------------------

    /**
     * Takes the persistable permission for a folder returned by the system folder picker and
     * remembers it as the custom location. Nothing is written to the preferences yet.
     *
     * @return false if the folder cannot be written to.
     */
    fun chooseCustomFolder(data: Intent?): Boolean {
        val uri = data?.data ?: return false
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val resolver = app.contentResolver
        val granted = runCatching { resolver.takePersistableUriPermission(uri, flags) }.isSuccess
        val writable = granted && runCatching {
            DocumentFile.fromTreeUri(app, uri)?.let { it.isDirectory && it.canWrite() } == true
        }.getOrDefault(false)
        if (!writable) {
            if (granted && uri.toString() != initialStorage.treeUri) {
                runCatching { resolver.releasePersistableUriPermission(uri, flags) }
            }
            return false
        }
        if (takenTreeUri != null && takenTreeUri != uri.toString()) releaseTakenUri()
        takenTreeUri = uri.toString()
        storage = StorageDraft(useCustom = true, treeUri = uri.toString())
        return true
    }

    fun useDefaultStorage() {
        releaseTakenUri()
        storage = StorageDraft(useCustom = false, treeUri = null)
    }

    /** Switches back to a custom folder that was already chosen earlier in the wizard. */
    fun useChosenCustomStorage() {
        val uri = storage.treeUri ?: takenTreeUri ?: initialStorage.treeUri ?: return
        storage = StorageDraft(useCustom = true, treeUri = uri)
    }

    private fun releaseTakenUri() {
        val uri = takenTreeUri ?: return
        takenTreeUri = null
        if (uri == initialStorage.treeUri) return
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { app.contentResolver.releasePersistableUriPermission(uri.toUri(), flags) }
    }

    // ---- appearance --------------------------------------------------------------------------

    fun updateAppearance(transform: (AppearanceDraft) -> AppearanceDraft) {
        appearance = transform(appearance)
    }

    // ---- security ----------------------------------------------------------------------------

    fun updateSecurity(transform: (SecurityDraft) -> SecurityDraft) {
        security = transform(security)
    }

    // ---- backup ------------------------------------------------------------------------------

    var backupState by mutableStateOf<BackupUiState>(BackupUiState.Idle)
        private set

    /** Categories (everything except settings) that will be restored. */
    var restoreSections by mutableStateOf<Set<BackupManager.Section>>(emptySet())
        private set

    /** Settings groups that will be restored; empty means settings are left alone. */
    var restoreSettingsGroups by mutableStateOf<Set<SettingsGroup>>(emptySet())
        private set

    val canRestore: Boolean
        get() = backupState is BackupUiState.Ready &&
                (restoreSections.isNotEmpty() || restoreSettingsGroups.isNotEmpty())

    fun settingsGroupsInBackup(): Set<SettingsGroup> =
        (backupState as? BackupUiState.Ready)?.let {
            if (BackupManager.Section.SETTINGS in it.info.sections) {
                SettingsGroup.presentIn(it.info.settingsKeys)
            } else emptySet()
        }.orEmpty()

    /** Reads and validates the chosen file. Nothing is imported until [restore] is confirmed. */
    fun inspectBackup(uri: Uri) {
        backupState = BackupUiState.Reading
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { BackupManager.inspect(app, uri) }
            }
            result.onSuccess { info ->
                restoreSections = info.sections - BackupManager.Section.SETTINGS
                restoreSettingsGroups =
                    if (BackupManager.Section.SETTINGS in info.sections) {
                        SettingsGroup.presentIn(info.settingsKeys)
                    } else emptySet()
                backupState = BackupUiState.Ready(uri, info)
            }.onFailure { error ->
                Log.w(TAG, "Backup rejected", error)
                backupState = BackupUiState.Error((error as? BackupInvalidException)?.reason)
            }
        }
    }

    fun clearBackup() {
        if (backupState is BackupUiState.Restoring) return
        backupState = BackupUiState.Idle
        restoreSections = emptySet()
        restoreSettingsGroups = emptySet()
    }

    fun toggleRestoreSection(section: BackupManager.Section) {
        restoreSections =
            if (section in restoreSections) restoreSections - section else restoreSections + section
    }

    fun toggleRestoreGroup(group: SettingsGroup) {
        restoreSettingsGroups =
            if (group in restoreSettingsGroups) restoreSettingsGroups - group
            else restoreSettingsGroups + group
    }

    fun setAllRestoreSelected(selected: Boolean) {
        val ready = backupState as? BackupUiState.Ready ?: return
        restoreSections = if (selected) ready.info.sections - BackupManager.Section.SETTINGS
        else emptySet()
        restoreSettingsGroups = if (selected) settingsGroupsInBackup() else emptySet()
    }

    /** Restores the selected categories. Must only be called after the user confirmed. */
    fun restore() {
        val ready = backupState as? BackupUiState.Ready ?: return
        val groups = restoreSettingsGroups
        val sections = restoreSections +
                (if (groups.isNotEmpty()) setOf(BackupManager.Section.SETTINGS) else emptySet())
        if (sections.isEmpty()) return

        val present = settingsGroupsInBackup()
        val filter: ((String) -> Boolean)? =
            if (groups.isEmpty() || groups.containsAll(present)) null
            else { key -> SettingsGroup.of(key) in groups }

        val languageBefore = AppearancePreferences.state.value.language
        val darkModeBefore = AppearancePreferences.state.value.darkMode
        backupState = BackupUiState.Restoring
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { BackupManager.importFrom(app, ready.uri, sections, filter) }
            }
            result.onSuccess {
                val storageReset = withContext(Dispatchers.IO) { sanitizeRestoredStorage() }
                val state = AppearancePreferences.state.value
                if (state.language != languageBefore) AppLocale.applyAppLanguage(state.language)
                if (state.darkMode != darkModeBefore) ThemeUtils.applyDarkModeFromPreferences(app)
                reloadDrafts()
                backupState = BackupUiState.Restored(sections.size, storageReset)
            }.onFailure { error ->
                Log.e(TAG, "Backup restore failed", error)
                backupState = BackupUiState.Error(null)
            }
        }
    }

    /**
     * A backup can carry a custom download folder whose access permission does not exist on this
     * installation. Using it would make downloads fail, so fall back to the default storage.
     *
     * @return true if the stored folder had to be reset.
     */
    private fun sanitizeRestoredStorage(): Boolean {
        val uriString = Preferences.safDownloadPath
        if (Preferences.isUsePrivateStorage && uriString.isNullOrBlank()) return false
        val usable = !uriString.isNullOrBlank() && runCatching {
            val uri = uriString.toUri()
            app.contentResolver.persistedUriPermissions.any {
                it.uri == uri && it.isWritePermission
            }
        }.getOrDefault(false)
        if (usable) return false
        Preferences.preferenceSp.edit(commit = true) {
            putBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE, true)
            remove(SafFileManager.KEY_TREE_URI)
        }
        return true
    }

    // ---- completion --------------------------------------------------------------------------

    /** Marks the wizard as skipped; no draft is applied, everything stays on its defaults. */
    fun skipSetup() {
        releaseTakenUri()
        SetupPreferences.markCompleted(app, SetupPreferences.Outcome.SKIPPED)
    }

    /**
     * Writes all drafts to the real preferences and records that setup is complete.
     *
     * The completion flag is only written after every preference was saved, so a failure leaves
     * the wizard available on the next launch. The launcher-icon switch happens last: it is the one
     * change a launcher may react to by restarting the app, and by then everything is saved.
     */
    fun finish(): Result<SetupFinishResult> = runCatching {
        val prefs = Preferences.preferenceSp
        val previousSite = Preferences.siteType

        if (website != initialWebsite) {
            Preferences.siteType = website.defaultSite
            Preferences.disabledSites = website.disabled
            website.disabled.forEach { Preferences.unpinSite(it) }
        }

        if (storage != initialStorage) {
            prefs.edit(commit = true) {
                val uri = storage.treeUri
                if (storage.useCustom && uri != null) {
                    putBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE, false)
                    putString(SafFileManager.KEY_TREE_URI, uri)
                } else {
                    putBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE, true)
                    remove(SafFileManager.KEY_TREE_URI)
                }
            }
        }

        val darkModeChanged = appearance.darkMode != initialAppearance.darkMode
        if (appearance != initialAppearance) {
            prefs.edit(commit = true) {
                putString(SettingsPreferenceKeys.USE_DARK_MODE, appearance.darkMode)
                putString(SettingsPreferenceKeys.THEME_COLOR, appearance.themeColor)
                putString(SettingsPreferenceKeys.UI_STYLE, appearance.uiStyle.key)
                putString(SettingsPreferenceKeys.UI_DENSITY, appearance.uiDensity.key)
                putString(SettingsPreferenceKeys.APP_FONT_SCALE, appearance.fontScale.key)
                putBoolean(SettingsPreferenceKeys.UI_ANIMATIONS, appearance.animationsEnabled)
            }
        }

        if (security != initialSecurity) {
            prefs.edit(commit = true) {
                putBoolean(SettingsPreferenceKeys.USE_LOCK_SCREEN, security.appLock)
                putInt(SettingsPreferenceKeys.APP_LOCK_TIMEOUT, security.lockTimeoutSeconds)
                putBoolean(SettingsPreferenceKeys.HIDE_APP_PREVIEW, security.screenshotProtection)
            }
            ScreenSecurity.applyToCurrent()
        }

        SetupPreferences.markCompleted(app, SetupPreferences.Outcome.FINISHED)

        if (darkModeChanged) ThemeUtils.applyDarkModeFromPreferences(app)

        var launcherFailed = false
        if (security.launcherAlias != initialSecurity.launcherAlias) {
            launcherFailed = !switchLauncherVerified(security.launcherAlias, initialSecurity.launcherAlias)
            if (!launcherFailed) {
                prefs.edit(commit = true) {
                    putString(SettingsPreferenceKeys.FAKE_LAUNCHER_ICON, security.launcherAlias)
                }
            }
        }

        SetupFinishResult(
            site = Preferences.siteType,
            siteChanged = Preferences.siteType != previousSite,
            launcherSwitchFailed = launcherFailed,
        )
    }

    /**
     * Switches the launcher activity alias and checks that Android really applied it. If it did
     * not, the previous alias is restored so the app never ends up without a launcher entry.
     */
    private fun switchLauncherVerified(alias: String, previous: String): Boolean {
        val application = app as? HanimeApplication ?: return false
        return runCatching {
            application.switchLauncher(alias)
            val state = app.packageManager.getComponentEnabledSetting(
                android.content.ComponentName(app, alias)
            )
            val applied = state == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            if (!applied) application.switchLauncher(previous)
            applied
        }.getOrElse {
            Log.e(TAG, "Launcher switch failed", it)
            runCatching { application.switchLauncher(previous) }
            false
        }
    }

    /** Human readable name of the folder behind [uri], for display only. */
    fun folderDisplayName(context: Context, uri: String): String = runCatching {
        DocumentFile.fromTreeUri(context, uri.toUri())?.name
    }.getOrNull() ?: uri.toUri().lastPathSegment ?: uri

    companion object {
        private const val TAG = "SetupViewModel"
        private const val KEY_STEP = "setup_step"
    }
}
