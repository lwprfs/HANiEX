package com.yenaly.han1meviewer.logic.prefs

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One SharedPreferences value with its original type, so it can be written back to the exact same
 * legacy key with the exact same type. Exactly one value field is set, selected by [type].
 */
@Serializable
data class MirrorValue(
    val type: String,
    val boolValue: Boolean? = null,
    val intValue: Int? = null,
    val longValue: Long? = null,
    val floatValue: Float? = null,
    val stringValue: String? = null,
    val stringSet: List<String>? = null,
)

/**
 * Content of the DataStore file. [entries] is keyed by the **legacy SharedPreferences key name,
 * byte for byte** (including the `__<site>` suffix of per-site network keys).
 */
@Serializable
data class MirrorState(
    @SerialName("settings_migrated_v1") val migrated: Boolean = false,
    val entries: Map<String, MirrorValue> = emptyMap(),
)

/**
 * The single place that maps legacy SharedPreferences entries to and from the DataStore mirror.
 * Pure Kotlin (no Android classes) so it can be unit-tested on the JVM.
 */
object LegacyKeyMapper {

    const val TYPE_BOOLEAN = "boolean"
    const val TYPE_INT = "int"
    const val TYPE_LONG = "long"
    const val TYPE_FLOAT = "float"
    const val TYPE_STRING = "string"
    const val TYPE_STRING_SET = "string_set"

    private val SENSITIVE_PARTS = listOf(
        "cookie", "token", "password", "passwd", "secret", "auth", "credential", "uuid",
    )

    // The prefix / exact-key rules of BackupManager.cookieSectionOfKey that contain none of the
    // words above. Keep in sync with that function.
    private val SENSITIVE_PREFIXES = listOf(
        "missav_cf_", "hm_cf_", "hentaimama_user_", "rouvideo_user_",
    )
    private val SENSITIVE_EXACT = setOf("xhamster_user_cache")

    /**
     * Cookie / login / token keys are never copied into the mirror: they stay in SharedPreferences
     * only, until their site is migrated (docs/MIGRATION_PLAN.md, section 3, point 4). This is
     * deliberately broader than BackupManager's cookie sections; over-excluding is harmless because
     * SharedPreferences is still the source of truth.
     */
    fun isSensitiveKey(key: String): Boolean {
        val lower = key.lowercase()
        return SENSITIVE_PARTS.any { lower.contains(it) } ||
                SENSITIVE_PREFIXES.any { lower.startsWith(it) } ||
                lower in SENSITIVE_EXACT
    }

    fun isMirrored(key: String): Boolean = !isSensitiveKey(key)

    /** Returns null for a value type SharedPreferences cannot hold (it is then skipped). */
    fun toMirrorValue(value: Any?): MirrorValue? = when (value) {
        is Boolean -> MirrorValue(TYPE_BOOLEAN, boolValue = value)
        is Int -> MirrorValue(TYPE_INT, intValue = value)
        is Long -> MirrorValue(TYPE_LONG, longValue = value)
        is Float -> MirrorValue(TYPE_FLOAT, floatValue = value)
        is String -> MirrorValue(TYPE_STRING, stringValue = value)
        is Set<*> -> MirrorValue(
            TYPE_STRING_SET,
            stringSet = value.filterIsInstance<String>().sorted(),
        )
        else -> null
    }

    /** Inverse of [toMirrorValue]; the result has the same runtime type SharedPreferences returns. */
    fun toLegacyValue(value: MirrorValue): Any? = when (value.type) {
        TYPE_BOOLEAN -> value.boolValue
        TYPE_INT -> value.intValue
        TYPE_LONG -> value.longValue
        TYPE_FLOAT -> value.floatValue
        TYPE_STRING -> value.stringValue
        TYPE_STRING_SET -> value.stringSet?.toSet()
        else -> null
    }

    /** Mirror of a whole `SharedPreferences.getAll()` map, minus sensitive keys and unknown types. */
    fun snapshotOf(all: Map<String, *>): Map<String, MirrorValue> {
        val result = LinkedHashMap<String, MirrorValue>()
        for ((key, value) in all) {
            if (!isMirrored(key)) continue
            val mirrored = toMirrorValue(value) ?: continue
            result[key] = mirrored
        }
        return result
    }

    /** Back to the legacy key -> value map, e.g. for comparing against `SharedPreferences.getAll()`. */
    fun toLegacyMap(entries: Map<String, MirrorValue>): Map<String, Any> {
        val result = LinkedHashMap<String, Any>()
        for ((key, value) in entries) {
            val legacy = toLegacyValue(value) ?: continue
            result[key] = legacy
        }
        return result
    }
}
