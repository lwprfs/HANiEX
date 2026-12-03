package com.yenaly.han1meviewer.logic.prefs

import android.content.Context
import android.content.SharedPreferences
import com.yenaly.han1meviewer.util.applicationContext

object LegacyFilePrefs {

    fun packageFile(): SharedPreferences = file(applicationContext.packageName)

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
