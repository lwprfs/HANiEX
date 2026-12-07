package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsAlbumMeta
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsCard
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsDetail
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsListPage
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.parser.CosplayboobsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import dagger.Lazy

@Singleton
class CosplayboobsRepo @Inject constructor(
    private val cosplayboobsNetwork: Lazy<CosplayboobsNetwork>,
) {


    private val detailCache = object : LinkedHashMap<String, CosplayboobsDetail>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CosplayboobsDetail>?) = size > 12
    }

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = cosplayboobsNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun page(url: String, collectTerms: Boolean): Result<CosplayboobsListPage> = runCatching {
        val html = fetchHtml(url)
        withContext(Dispatchers.Default) { CosplayboobsParser.parseListPage(html, collectTerms) }
    }

    suspend fun search(query: String): Result<CosplayboobsListPage> =
        page(CosplayboobsConstants.searchUrl(query), collectTerms = false)

    @Suppress("UNUSED_PARAMETER")
    suspend fun liveSearch(query: String): Result<List<CosplayboobsCard>> =
        Result.success(emptyList())

    private fun chunkRequest(meta: CosplayboobsAlbumMeta, pageUrl: String, offset: Int, limit: Int): Request {
        val body = JSONObject()
            .put("album_id", meta.albumId.toLongOrNull() ?: meta.albumId)
            .put("owner_id", meta.ownerId.toLongOrNull() ?: meta.ownerId)
            .put("download", meta.download)
            .put("download_id", meta.downloadId)
            .put("offset", offset)
            .put("limit", limit)
            .put("title", meta.title)
            .put("counter", 2)
            .toString()
        return Request.Builder()
            .url("${CosplayboobsConstants.BASE_URL}/cms/load-more-photos.php")
            .header("Accept", "*/*")
            .header("Origin", CosplayboobsConstants.BASE_URL)
            .header("Referer", pageUrl)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
    }

    private suspend fun fetchChunk(meta: CosplayboobsAlbumMeta, pageUrl: String, offset: Int, limit: Int): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                cosplayboobsNetwork.get().sharedOkHttpClient.newCall(chunkRequest(meta, pageUrl, offset, limit))
                    .execute().use { resp ->
                        if (!resp.isSuccessful) null else resp.body.string()
                    }
            }.getOrNull()
        }

    private suspend fun loadRemainingPhotos(detail: CosplayboobsDetail): CosplayboobsDetail {
        val meta = detail.albumMeta ?: return detail
        if (meta.total <= meta.initial) return detail
        val photos = LinkedHashSet<String>(detail.photos)
        var offset = meta.initial
        var limit = 50
        var requests = 0
        while (offset < meta.total && requests < MAX_CHUNK_REQUESTS) {
            requests++
            val want = minOf(limit, meta.total - offset)
            var json = fetchChunk(meta, detail.pageUrl, offset, want)
            if (json == null && limit != 5) {
                limit = 5
                json = fetchChunk(meta, detail.pageUrl, offset, minOf(limit, meta.total - offset))
            }
            if (json == null) break
            val size = CosplayboobsParser.photoChunkSize(json)
            if (size <= 0) break
            photos += CosplayboobsParser.parsePhotoChunk(json)
            offset += size
            if (size < want) limit = size.coerceAtLeast(1)
        }
        return detail.copy(photos = photos.toList())
    }

    suspend fun detail(slug: String): Result<CosplayboobsDetail> = runCatching {
        val html = fetchHtml(CosplayboobsConstants.postUrl(slug))
        val parsed = withContext(Dispatchers.Default) {
            CosplayboobsParser.parseDetail(html, slug) ?: throw IOException("Could not read post")
        }
        loadRemainingPhotos(parsed)
    }.onSuccess { d -> synchronized(detailCache) { detailCache[slug] = d } }

    suspend fun detailCached(slug: String): Result<CosplayboobsDetail> {
        val hit = synchronized(detailCache) { detailCache[slug] }
        return if (hit != null) Result.success(hit) else detail(slug)
    }

    companion object {
        private const val MAX_CHUNK_REQUESTS = 80

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): CosplayboobsRepo = SiteObjectsEntryPoint.get(applicationContext).cosplayboobsRepo()
    }
}
