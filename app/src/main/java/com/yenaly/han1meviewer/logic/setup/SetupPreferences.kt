package com.yenaly.han1meviewer.logic.setup

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.yenaly.han1meviewer.Preferences

object SetupPreferences {

    private const val TAG = "SetupPreferences"
    private const val FILE_NAME = "hanex_first_run_setup"
    private const val KEY_COMPLETED = "setup_completed"
    private const val KEY_COMPLETED_AT = "setup_completed_at"
    private const val KEY_OUTCOME = "setup_outcome"

    enum class Outcome {
        FINISHED,

        SKIPPED,

        EXISTING_INSTALLATION,
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun isCompleted(context: Context): Boolean {
        val sp = prefs(context)
        if (sp.contains(KEY_COMPLETED)) return sp.getBoolean(KEY_COMPLETED, false)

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
