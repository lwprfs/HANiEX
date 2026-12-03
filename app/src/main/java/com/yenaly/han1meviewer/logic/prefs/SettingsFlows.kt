package com.yenaly.han1meviewer.logic.prefs

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

fun StateFlow<SettingsSnapshot>.booleanFlow(key: String, default: Boolean): Flow<Boolean> =
    map { it.getBoolean(key, default) }.distinctUntilChanged()

fun StateFlow<SettingsSnapshot>.intFlow(key: String, default: Int): Flow<Int> =
    map { it.getInt(key, default) }.distinctUntilChanged()

fun StateFlow<SettingsSnapshot>.stringFlow(key: String, default: String?): Flow<String?> =
    map { it.getString(key, default) }.distinctUntilChanged()

fun StateFlow<SettingsSnapshot>.floatFlow(key: String, default: Float): Flow<Float> =
    map { it.getFloat(key, default) }.distinctUntilChanged()

fun StateFlow<SettingsSnapshot>.longFlow(key: String, default: Long): Flow<Long> =
    map { it.getLong(key, default) }.distinctUntilChanged()

fun StateFlow<SettingsSnapshot>.stringSetFlow(key: String, default: Set<String>?): Flow<Set<String>?> =
    map { it.getStringSet(key, default) }.distinctUntilChanged()
