package com.yenaly.han1meviewer.logic.setup

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.yenaly.han1meviewer.Preferences

/**
 * Persistent record of whether the first-time setup wizard has been completed.
 *
 * It deliberately lives in its **own** preference file and not in the settings store used by
 * [Preferences]:
 *  - restoring a backup (which rewrites the settings store) can neither set nor clear it,
 *  - it is not derived from the selected website or any other website preference,
 *  - clearing the application data removes it, so the wizard appears again naturally,
 *  - updating the application keeps it, so the wizard never reappears because of an update.
 *
 * The flag is written with `commit()` and only by [markCompleted], which the wizard calls after a
 * successful finish or an explicit skip.
 */
object SetupPreferences {

    private const val TAG = "SetupPreferences"
    private const val FILE_NAME = "hanex_first_run_setup"
    private const val KEY_COMPLETED = "setup_completed"
    private const val KEY_COMPLETED_AT = "setup_completed_at"
    private const val KEY_OUTCOME = "setup_outcome"

    enum class Outcome {
        /** The user went through the wizard and pressed Finish. */
        FINISHED,

        /** The user chose to set everything up later. */
        SKIPPED,

        /** An installation that predates the wizard; it was never shown and never will be. */
        EXISTING_INSTALLATION,
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /**
     * @return true when the wizard must not be shown (again).
     */
    fun isCompleted(context: Context): Boolean {
        val sp = prefs(context)
        if (sp.contains(KEY_COMPLETED)) return sp.getBoolean(KEY_COMPLETED, false)

        // No record yet: either a brand-new installation, or an installation that was in use
        // before this wizard existed. The latter must never see the wizard because of an update.
        if (isExistingInstallation(context)) {
            markCompleted(context, Outcome.EXISTING_INSTALLATION)
            return true
        }
        return false
    }

    fun markCompleted(context: Context, outcome: Outcome) {
        prefs(context).edit(commit = true) {
            putBoolean(KEY_COMPLETED, true)
            putLong(KEY_COMPLETED_AT, System.currentTimeMillis())
            putString(KEY_OUTCOME, outcome.name)
        }
        Log.i(TAG, "Setup marked as completed: $outcome")
    }

    /**
     * An installation counts as "existing" when the usage notice was already accepted (it has been
     * used), or when the package has been updated and already holds settings. A fresh install has
     * neither, and a user who cleared the application data has no settings left either.
     */
    private fun isExistingInstallation(context: Context): Boolean = runCatching {
        if (Preferences.usageNoticeAccepted) return@runCatching true
        val info = context.packageManager.getPackageInfoCompat(context.packageName)
        val wasUpdated = info.lastUpdateTime > info.firstInstallTime
        wasUpdated && Preferences.preferenceSp.all.isNotEmpty()
    }.getOrDefault(false)

    @Suppress("DEPRECATION")
    private fun PackageManager.getPackageInfoCompat(packageName: String) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            getPackageInfo(packageName, 0)
        }
}
