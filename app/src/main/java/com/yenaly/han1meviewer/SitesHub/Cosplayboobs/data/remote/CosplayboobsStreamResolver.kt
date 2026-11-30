package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote

import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsStream
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsVideoRef

object CosplayboobsStreamResolver {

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
}
