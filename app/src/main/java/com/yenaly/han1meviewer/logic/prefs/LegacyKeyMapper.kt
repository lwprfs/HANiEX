package com.yenaly.han1meviewer.logic.prefs

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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

@Serializable
data class MirrorState(
    @SerialName("settings_migrated_v1") val migrated: Boolean = false,
    val entries: Map<String, MirrorValue> = emptyMap(),
)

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

    private val SENSITIVE_PREFIXES = listOf(
        "missav_cf_", "hm_cf_", "hentaimama_user_", "rouvideo_user_",
    )
    private val SENSITIVE_EXACT = setOf("xhamster_user_cache")

    fun isSensitiveKey(key: String): Boolean {
        val lower = key.lowercase()
        return SENSITIVE_PARTS.any { lower.contains(it) } ||
                SENSITIVE_PREFIXES.any { lower.startsWith(it) } ||
                lower in SENSITIVE_EXACT
    }

    fun isMirrored(key: String): Boolean = !isSensitiveKey(key)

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

    fun toLegacyValue(value: MirrorValue): Any? = when (value.type) {
        TYPE_BOOLEAN -> value.boolValue
        TYPE_INT -> value.intValue
        TYPE_LONG -> value.longValue
        TYPE_FLOAT -> value.floatValue
        TYPE_STRING -> value.stringValue
        TYPE_STRING_SET -> value.stringSet?.toSet()
        else -> null
    }

    fun snapshotOf(all: Map<String, *>): Map<String, MirrorValue> {
        val result = LinkedHashMap<String, MirrorValue>()
        for ((key, value) in all) {
            if (!isMirrored(key)) continue
            val mirrored = toMirrorValue(value) ?: continue
            result[key] = mirrored
        }
        return result
    }

    fun toLegacyMap(entries: Map<String, MirrorValue>): Map<String, Any> {
        val result = LinkedHashMap<String, Any>()
        for ((key, value) in entries) {
            val legacy = toLegacyValue(value) ?: continue
            result[key] = legacy
        }
        return result
    }
}
