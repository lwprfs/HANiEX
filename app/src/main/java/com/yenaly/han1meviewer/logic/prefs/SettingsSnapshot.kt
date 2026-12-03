package com.yenaly.han1meviewer.logic.prefs

/**
 * Immutable, in-memory view of the managed settings (every non-sensitive key, see [SettingsKeys]) keyed by the **legacy
 * SharedPreferences key name, byte for byte**. Key presence is meaningful: per-site network
 * inheritance ("a site owns proxy/DoH/hosts only if its own `proxy_type__<site>` / `use_doh__<site>`
 * key exists") is answered by [contains], exactly as `SharedPreferences.contains` did.
 *
 * Reads never block and never touch Android classes, so this is safe on OkHttp interceptor threads
 * and in plain JVM tests. A value stored under a key with a different type reads as the default
 * (SharedPreferences would throw ClassCastException there).
 */
class SettingsSnapshot private constructor(private val values: Map<String, Any>) {

    operator fun contains(key: String): Boolean = values.containsKey(key)

    fun getString(key: String, default: String?): String? =
        (values[key] as? String) ?: default

    fun getInt(key: String, default: Int): Int =
        (values[key] as? Int) ?: default

    fun getBoolean(key: String, default: Boolean): Boolean =
        (values[key] as? Boolean) ?: default

    fun getLong(key: String, default: Long): Long =
        (values[key] as? Long) ?: default

    fun getFloat(key: String, default: Float): Float =
        (values[key] as? Float) ?: default

    @Suppress("UNCHECKED_CAST")
    fun getStringSet(key: String, default: Set<String>?): Set<String>? =
        ((values[key] as? Set<*>)?.takeIf { set -> set.all { it is String } } as? Set<String>)
            ?: default

    /** New snapshot with [changes] applied; a null value removes the key. */
    fun with(changes: Map<String, Any?>): SettingsSnapshot {
        if (changes.isEmpty()) return this
        val next = LinkedHashMap(values)
        for ((key, value) in changes) {
            if (value == null) next.remove(key) else next[key] = frozen(value)
        }
        return SettingsSnapshot(next)
    }

    fun toMap(): Map<String, Any> = LinkedHashMap(values)

    val size: Int get() = values.size

    override fun equals(other: Any?): Boolean =
        other is SettingsSnapshot && other.values == values

    override fun hashCode(): Int = values.hashCode()

    override fun toString(): String = "SettingsSnapshot(${values.size} keys)"

    companion object {
        /** Sets are copied so a caller mutating its own set can never change the snapshot. */
        private fun frozen(value: Any): Any =
            if (value is Set<*>) LinkedHashSet(value) else value

        val EMPTY = SettingsSnapshot(emptyMap())

        /**
         * Keeps only managed, non-sensitive keys. Any non-null value is kept as is (even one of an
         * unexpected type) so that [contains] answers like `SharedPreferences.contains`.
         */
        fun of(all: Map<String, *>): SettingsSnapshot {
            val result = LinkedHashMap<String, Any>()
            for ((key, value) in all) {
                if (value == null || !SettingsKeys.isManaged(key)) continue
                result[key] = frozen(value)
            }
            return SettingsSnapshot(result)
        }
    }
}
