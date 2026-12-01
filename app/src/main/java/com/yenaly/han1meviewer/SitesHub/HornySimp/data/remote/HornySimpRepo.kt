package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpDetail
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpListPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelsPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSuggestion
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.parser.HornySimpParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object HornySimpRepo {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = HornySimpNetwork.service.get(url)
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

    /** Live model/tag suggestions (same endpoint as the website's search box). */
    suspend fun suggest(query: String): Result<List<HornySimpSuggestion>> = runCatching {
        val q = query.trim()
        if (q.length < HornySimpConstants.SUGGEST_MIN_CHARS) return@runCatching emptyList()
        val key = q.lowercase()
        synchronized(suggestCache) { suggestCache[key] }?.let { return@runCatching it }
        val parsed = withContext(Dispatchers.IO) {
            val response = HornySimpNetwork.service.getJson(HornySimpConstants.suggestUrl(q))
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
            HornySimpStreamResolver.resolve(parsed.embeds, parsed.pageUrl)
        }
        sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            HornySimpNetwork.rememberStreamReferer(code, it)
        }
        parsed.copy(sources = sources)
    }
}
