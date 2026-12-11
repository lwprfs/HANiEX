package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyCategory
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyDetail
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyListPage
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.parser.CandidShinyParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy
import android.util.Log
import com.yenaly.han1meviewer.util.logHost

@Singleton
class CandidShinyRepo @Inject constructor(
    private val candidShinyNetwork: Lazy<CandidShinyNetwork>,
    private val candidShinyStreamResolver: Lazy<CandidShinyStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = fetchPage(url).first

    /** Body plus the url the request ended on (after redirects). */
    private suspend fun fetchPage(url: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val response = candidShinyNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        val finalUrl = response.raw().request.url.toString()
        (response.body()?.string().orEmpty()) to finalUrl
    }

    suspend fun listing(path: String, page: Int): Result<CandidShinyListPage> = runCatching {
        withContext(Dispatchers.Default) {
            CandidShinyParser.parseListPage(fetchHtml(CandidShinyConstants.pagedUrl(path, page)))
        }
    }

    /**
     * `POST /search` with `search=<query>`. Only the first result page is known to exist:
     * the page-2 URL format was never captured, so later pages return an empty page.
     */
    suspend fun search(query: String, page: Int): Result<CandidShinyListPage> = runCatching {
        if (page > 1) return@runCatching CandidShinyListPage(emptyList(), false)
        val html = withContext(Dispatchers.IO) {
            val response = candidShinyNetwork.get().service
                .search(CandidShinyConstants.SEARCH_URL, query.trim())
            if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
            response.body()?.string().orEmpty()
        }
        withContext(Dispatchers.Default) { CandidShinyParser.parseListPage(html) }
    }

    /** Home (`/`) shows the 54 category cards with covers; `/categories/` is the plain fallback. */
    suspend fun categories(): Result<List<CandidShinyCategory>> = runCatching {
        withContext(Dispatchers.Default) {
            val fromHome = CandidShinyParser.parseCategories(fetchHtml(CandidShinyConstants.HOME_URL))
            fromHome.ifEmpty {
                CandidShinyParser.parseCategories(fetchHtml(CandidShinyConstants.CATEGORIES_URL))
            }
        }
    }

    suspend fun detail(code: String): Result<CandidShinyDetail> = runCatching {
        val (html, finalUrl) = fetchPage(CandidShinyConstants.videoUrl(code))
        val parsed = withContext(Dispatchers.Default) {
            CandidShinyParser.parseDetail(html, code, finalUrl)
                ?: throw IOException("Could not read video page")
        }
        Log.i(TAG, "detail: final=${finalUrl.logHost()} embeds=${parsed.embeds.size}")
        val sources = withContext(Dispatchers.IO) {
            candidShinyStreamResolver.get().resolve(parsed.embeds, parsed.pageUrl)
        }
        Log.i(TAG, "detail: sources=${sources.size}")
        sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            candidShinyNetwork.get().rememberStreamReferer(code, it)
        }
        parsed.copy(sources = sources)
    }

    companion object {
        private const val TAG = "CandidShinyRepo"

        fun instance(): CandidShinyRepo = SiteObjectsEntryPoint.get(applicationContext).candidShinyRepo()
    }
}
