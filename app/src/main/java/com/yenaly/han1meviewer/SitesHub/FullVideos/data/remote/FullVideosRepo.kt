package com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.model.FullVideosDetail
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.model.FullVideosEntityPage
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.model.FullVideosListPage
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.parser.FullVideosParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class FullVideosRepo @Inject constructor(
    private val fullVideosNetwork: Lazy<FullVideosNetwork>,
) {

    private val RETRYABLE_CODES = setOf(408, 425, 429, 500, 502, 503, 504, 520, 521, 522, 523, 524)

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        var last: IOException = IOException("Request failed")
        for (attempt in 1..MAX_ATTEMPTS) {
            if (attempt > 1) delay(500L * (attempt - 1))
            try {
                val response = fullVideosNetwork.get().service.get(url)
                if (response.isSuccessful) {
                    val body = response.body()?.string().orEmpty()
                    if (body.isNotBlank()) return@withContext body
                    last = IOException("Empty response")
                    continue
                }
                val code = response.code()
                response.errorBody()?.close()
                last = IOException("HTTP $code")
                if (code !in RETRYABLE_CODES) break
            } catch (e: IOException) {
                last = e
            }
        }
        throw last
    }

    suspend fun listing(path: String, page: Int): Result<FullVideosListPage> = runCatching {
        withContext(Dispatchers.Default) {
            FullVideosParser.parseListPage(fetchHtml(FullVideosConstants.pagedUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<FullVideosListPage> = runCatching {
        withContext(Dispatchers.Default) {
            FullVideosParser.parseListPage(fetchHtml(FullVideosConstants.searchUrl(query, page)))
        }
    }

    suspend fun entities(
        kind: FullVideosConstants.EntityKind,
        sortPath: String,
        page: Int,
    ): Result<FullVideosEntityPage> = runCatching {
        withContext(Dispatchers.Default) {
            val html = fetchHtml(FullVideosConstants.entityListUrl(kind, sortPath, page))
            when (kind) {
                FullVideosConstants.EntityKind.CATEGORIES -> FullVideosParser.parseCategories(html)
                FullVideosConstants.EntityKind.MODELS -> FullVideosParser.parseModels(html)
                FullVideosConstants.EntityKind.SITES -> FullVideosParser.parseSites(html)
            }
        }
    }

    suspend fun detail(code: String): Result<FullVideosDetail> = runCatching {
        withContext(Dispatchers.Default) {
            val url = FullVideosConstants.videoUrl(code)
            FullVideosParser.parseDetail(fetchHtml(url), code)
                ?: FullVideosParser.parseDetail(fetchHtml(url), code)
                ?: throw IOException("Could not read video page")
        }
    }

    companion object {
    private const val MAX_ATTEMPTS = 3
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): FullVideosRepo = SiteObjectsEntryPoint.get(applicationContext).fullVideosRepo()
    }
}
