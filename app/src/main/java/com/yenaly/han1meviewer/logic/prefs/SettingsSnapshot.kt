package com.yenaly.han1meviewer.logic.prefs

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
        private fun frozen(value: Any): Any =
            if (value is Set<*>) LinkedHashSet(value) else value

        val EMPTY = SettingsSnapshot(emptyMap())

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
