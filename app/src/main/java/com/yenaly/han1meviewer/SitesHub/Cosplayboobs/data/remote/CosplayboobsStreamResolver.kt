package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsStream
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsVideoRef

@Singleton
class CosplayboobsStreamResolver @Inject constructor() {

    @Suppress("UNUSED_PARAMETER")
    suspend fun resolve(ref: CosplayboobsVideoRef, pageUrl: String): List<CosplayboobsStream> =
        listOf(
            CosplayboobsStream(
                url = ref.url,
                label = "auto",
                referer = CosplayboobsConstants.STREAM_REFERER,
                origin = CosplayboobsConstants.STREAM_ORIGIN,
            ),
        )

    fun choose(streams: List<CosplayboobsStream>, @Suppress("UNUSED_PARAMETER") preferred: String): CosplayboobsStream? =
        streams.firstOrNull()

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): CosplayboobsStreamResolver = SiteObjectsEntryPoint.get(applicationContext).cosplayboobsStreamResolver()
    }
}
