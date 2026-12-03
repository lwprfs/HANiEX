package com.yenaly.han1meviewer.logic.prefs

import android.content.Context
import android.content.SharedPreferences
import com.yenaly.han1meviewer.util.applicationContext

/**
 * Phase 4: replacement for the generic `getSpValue` / `putSpValue` helpers (deleted).
 *
 * A handful of old keys never lived in the default settings file but in SharedPreferences files of
 * their own: `<package name>` (login flag, login / Cloudflare cookie, clipboard, update node and popup
 * time) and `setting_pref` (home announcement dismiss time). Moving them would break rollback to an
 * older APK, so they stay in exactly those files under exactly those keys; only the untyped generic
 * helper (which could also Java-serialize arbitrary objects, which no caller used) is gone.
 *
 * These files are not part of the DataStore mirror and not part of `BackupManager` settings, as before.
 */
object LegacyFilePrefs {

    /** File name = package name, the default of the old helpers. */
    fun packageFile(): SharedPreferences = file(applicationContext.packageName)

    /** File used by the home announcement dialog. */
    fun settingPref(): SharedPreferences = file("setting_pref")

    private fun file(name: String): SharedPreferences =
        applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun getString(prefs: SharedPreferences, key: String, default: String): String =
        prefs.getString(key, default) ?: default

    fun putString(prefs: SharedPreferences, key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getBoolean(prefs: SharedPreferences, key: String, default: Boolean): Boolean =
        prefs.getBoolean(key, default)

    fun putBoolean(prefs: SharedPreferences, key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun getLong(prefs: SharedPreferences, key: String, default: Long): Long =
        prefs.getLong(key, default)

    fun putLong(prefs: SharedPreferences, key: String, value: Long) {
        prefs.edit().putLong(key, value).apply()
    }
}
