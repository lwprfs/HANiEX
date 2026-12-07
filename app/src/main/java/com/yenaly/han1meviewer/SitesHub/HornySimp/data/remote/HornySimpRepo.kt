package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpDetail
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpEngagement
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpListPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelsPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSuggestion
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.parser.HornySimpParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import dagger.Lazy

@Singleton
class HornySimpRepo @Inject constructor(
    private val hornySimpNetwork: Lazy<HornySimpNetwork>,
    private val hornySimpStreamResolver: Lazy<HornySimpStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = hornySimpNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<HornySimpListPage> = runCatching {
        withContext(Dispatchers.Default) {
            val first = HornySimpParser.parseListPage(
                fetchHtml(HornySimpConstants.pagedUrl(path, page))
            )

            val served = first.currentPage
            if (page > 1 && HornySimpConstants.isContentViewsPath(path) &&
                (served == null || served != page)
            ) {
                runCatching {
                    HornySimpParser.parseListPage(
                        fetchHtml(HornySimpConstants.pagedUrl(path, page, forceWpStyle = true))
                    )
                }.getOrNull()?.takeIf { it.items.isNotEmpty() } ?: first
            } else {
                first
            }
        }
    }

    suspend fun search(query: String, page: Int): Result<HornySimpListPage> = runCatching {
        withContext(Dispatchers.Default) {
            HornySimpParser.parseListPage(fetchHtml(HornySimpConstants.searchUrl(query, page)))
        }
    }

    private val suggestCache = object : LinkedHashMap<String, List<HornySimpSuggestion>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<HornySimpSuggestion>>?) =
            size > 64
    }

    suspend fun suggest(query: String): Result<List<HornySimpSuggestion>> = runCatching {
        val q = query.trim()
        if (q.length < HornySimpConstants.SUGGEST_MIN_CHARS) return@runCatching emptyList()
        val key = q.lowercase()
        synchronized(suggestCache) { suggestCache[key] }?.let { return@runCatching it }
        val parsed = withContext(Dispatchers.IO) {
            val response = hornySimpNetwork.get().service.getJson(HornySimpConstants.suggestUrl(q))
            if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
            HornySimpParser.parseSuggestions(response.body()?.string().orEmpty())
        }
        synchronized(suggestCache) { suggestCache[key] = parsed }
        parsed
    }

    suspend fun models(page: Int, letter: String = "", query: String = ""): Result<HornySimpModelsPage> =
        runCatching {
            withContext(Dispatchers.Default) {
                HornySimpParser.parseModelsPage(
                    fetchHtml(HornySimpConstants.modelsUrl(page, letter, query))
                )
            }
        }

    suspend fun detail(code: String): Result<HornySimpDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(HornySimpConstants.videoUrl(code))
            HornySimpParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val sources = withContext(Dispatchers.IO) {
            hornySimpStreamResolver.get().resolve(parsed.embeds, parsed.pageUrl)
        }
        sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            hornySimpNetwork.get().rememberStreamReferer(code, it)
        }
        parsed.copy(sources = sources)
    }

    private suspend fun postEngagement(
        endpoint: String,
        body: JSONObject,
        nonce: String,
        pageUrl: String,
    ): HornySimpEngagement = withContext(Dispatchers.IO) {
        val response = hornySimpNetwork.get().service.postJson(
            url = "${HornySimpConstants.BASE_URL}/wp-json/mng/v1/$endpoint",
            nonce = nonce,
            referer = pageUrl,
            origin = HornySimpConstants.BASE_URL,
            body = body.toString().toRequestBody("application/json".toMediaType()),
        )
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        HornySimpParser.parseEngagement(response.body()?.string().orEmpty())
            ?: throw IOException("Unexpected response")
    }

    suspend fun syncEngagement(postId: Long, nonce: String, pageUrl: String): Result<HornySimpEngagement> =
        runCatching {
            postEngagement("record-view", JSONObject().put("post_id", postId), nonce, pageUrl)
        }

    suspend fun vote(
        postId: Long,
        nonce: String,
        pageUrl: String,
        voteType: String,
    ): Result<HornySimpEngagement> = runCatching {
        postEngagement(
            "rate-video",
            JSONObject().put("post_id", postId).put("vote_type", voteType),
            nonce,
            pageUrl,
        )
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): HornySimpRepo = SiteObjectsEntryPoint.get(applicationContext).hornySimpRepo()
    }
}
