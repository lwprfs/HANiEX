package com.yenaly.han1meviewer.SitesHub.Strawberry.common

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

@Singleton
class StrawberryThumbCache @Inject constructor() {


    private val map = object : LinkedHashMap<String, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_ENTRIES
    }

    fun put(videoId: String, thumbUrl: String?) {
        if (videoId.isBlank() || thumbUrl.isNullOrBlank()) return
        synchronized(map) { map[videoId] = thumbUrl }
    }

    fun get(videoId: String): String? {
        if (videoId.isBlank()) return null
        return synchronized(map) { map[videoId] }
    }

    companion object {
        private const val MAX_ENTRIES = 2000

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryThumbCache = SiteObjectsEntryPoint.get(applicationContext).strawberryThumbCache()
    }
}
