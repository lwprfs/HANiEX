package com.yenaly.han1meviewer.logic.local

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import androidx.core.content.edit
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class PinnedTermStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val sp by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    private val _pins = MutableStateFlow(load())
    val pins: StateFlow<Map<String, List<String>>> = _pins.asStateFlow()

    private fun load(): Map<String, List<String>> = runCatching {
        sp.getString(KEY, null)?.let { json.decodeFromString<Map<String, List<String>>>(it) }
    }.getOrNull() ?: emptyMap()

    @Synchronized
    private fun update(transform: (Map<String, List<String>>) -> Map<String, List<String>>) {
        val next = transform(_pins.value)
        sp.edit { putString(KEY, json.encodeToString(next)) }
        _pins.value = next
    }

    fun isPinned(scope: String, key: String): Boolean = _pins.value[scope]?.contains(key) == true

    fun toggle(scope: String, key: String): Boolean {
        var nowPinned = false
        update { all ->
            val current = all[scope].orEmpty()
            val next = if (key in current) {
                current - key
            } else {
                nowPinned = true
                listOf(key) + current
            }
            if (next.isEmpty()) all - scope else all + (scope to next)
        }
        return nowPinned
    }

    fun replaceAll(pins: Map<String, List<String>>) = update { pins }

    companion object {
        private const val PREFS = "pinned_terms"
        private const val KEY = "pins_v1"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): PinnedTermStore = SiteObjectsEntryPoint.get(applicationContext).pinnedTermStore()
    }
}
