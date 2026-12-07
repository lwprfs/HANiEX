package com.yenaly.han1meviewer.SitesHub.Coomer.common

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import java.util.concurrent.ConcurrentHashMap

@Singleton
class CoomerThumbFallback @Inject constructor() {

    private val map = ConcurrentHashMap<String, String>()

    fun register(thumbUrl: String, fallbackUrl: String) {
        if (thumbUrl.isBlank() || fallbackUrl.isBlank() || thumbUrl == fallbackUrl) return
        if (map.size > MAX) map.clear()
        map[thumbUrl] = fallbackUrl
    }

    fun get(thumbUrl: String): String? = map[thumbUrl]

    companion object {
        private const val MAX = 4000

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): CoomerThumbFallback = SiteObjectsEntryPoint.get(applicationContext).coomerThumbFallback()
    }
}
