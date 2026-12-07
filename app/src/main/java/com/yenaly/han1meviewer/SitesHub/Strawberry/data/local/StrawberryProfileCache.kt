package com.yenaly.han1meviewer.SitesHub.Strawberry.data.local

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryUserProfile
import java.util.concurrent.ConcurrentHashMap

@Singleton
class StrawberryProfileCache @Inject constructor() {


    data class Entry(val profile: StrawberryUserProfile, val fetchedAt: Long)

    private val cache = ConcurrentHashMap<String, Entry>()

    @Volatile
    private var currentUsername: String? = null

    fun put(username: String, profile: StrawberryUserProfile) {
        if (username.isBlank()) return
        cache[username.lowercase()] = Entry(profile, System.currentTimeMillis())
    }

    fun get(username: String, ttlMs: Long = DEFAULT_TTL_MS): StrawberryUserProfile? {
        if (username.isBlank()) return null
        val entry = cache[username.lowercase()] ?: return null
        if (System.currentTimeMillis() - entry.fetchedAt > ttlMs) {
            cache.remove(username.lowercase())
            return null
        }
        return entry.profile
    }

    fun setCurrentUsername(username: String?) {
        val trimmed = username?.trim()?.takeIf { it.isNotBlank() }
        if (trimmed == null) {
            currentUsername = null
            return
        }
        currentUsername = trimmed
    }

    fun clearCurrentUsername() {
        currentUsername = null
    }

    fun getCurrentUsername(): String? = currentUsername

    fun current(): StrawberryUserProfile? = currentUsername?.let(::get)

    fun invalidate(username: String? = null) {
        if (username == null) cache.clear()
        else cache.remove(username.lowercase())
    }

    fun clearAll() {
        cache.clear()
        currentUsername = null
    }

    companion object {
        private const val DEFAULT_TTL_MS = 5 * 60 * 1000L

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryProfileCache = SiteObjectsEntryPoint.get(applicationContext).strawberryProfileCache()
    }
}
