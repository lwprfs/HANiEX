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
import okhttp3.Request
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

    /**
     * The site's own JS (`main_np.js`) POSTs every thumbnail it shows to `/l.php`
     * (`i[0]=<tn>`), and the browser always opens a video from that list page. A request that
     * never "saw" the thumbnail and has no list-page Referer is treated as a bot and bounced to
     * google.com, so the impression is replayed first. Best effort: failures are ignored.
     */
    private fun logImpression(code: String, listUrl: String) {
        val id = CandidShinyConstants.idOf(code).ifBlank { return }
        runCatching {
            val body = okhttp3.FormBody.Builder().add("i[0]", id).build()
            val request = Request.Builder()
                .url(CandidShinyConstants.BASE_URL + "/l.php")
                .header("Referer", listUrl)
                .header("Origin", CandidShinyConstants.BASE_URL)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "*/*")
                .post(body)
                .build()
            candidShinyNetwork.get().noRedirectClient.newCall(request).execute().close()
        }.onFailure { Log.w(TAG, "l.php failed", it) }
    }

    private fun isSiteHost(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
        return CandidShinyConstants.HOSTNAME.any { host == it || host.endsWith(".$it") }
    }

    /**
     * Loads a video page (`/shorts-bP_1`, `/spycam-lH8L`, ...). The site answers with a redirect to
     * `https://streamcash.to/embed/{id}`, and that id is all the stream needs. The redirect is
     * followed by hand: as soon as a hop points at the embed host (or carries a streamcash id) the
     * chain stops and the embed page is **not** downloaded here (streamcash is behind Cloudflare,
     * and the resolver treats a failed embed fetch as non-fatal). A hop to any other foreign host
     * (google.com = bot gate) is never followed; it is retried once, then reported as an error.
     */
    private suspend fun fetchDetailPage(code: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val url = CandidShinyConstants.videoUrl(code)
        val cat = CandidShinyConstants.categoryOf(code)
        val listUrl = CandidShinyConstants.BASE_URL + if (cat.isEmpty()) "/" else "/$cat/"
        val client = candidShinyNetwork.get().noRedirectClient
        var lastHost = ""
        repeat(2) { attempt ->
            logImpression(code, listUrl)
            if (attempt > 0) kotlinx.coroutines.delay(1_500)
            var current = url
            var referer = listUrl
            for (hop in 0 until MAX_REDIRECTS) {
                val request = Request.Builder().url(current).header("Referer", referer)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .build()
                val next: String? = client.newCall(request).execute().use { response ->
                    val location = response.header("Location")
                    if (response.code in REDIRECT_CODES && !location.isNullOrBlank()) {
                        return@use response.request.url.resolve(location)?.toString()
                            ?: throw IOException("Bad redirect")
                    }
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    return@withContext response.body.string() to current
                }
                if (next == null) break
                if (CandidShinyConstants.streamIdOf(next) != null) {
                    Log.i(TAG, "detail: redirected to embed ${next.logHost()}")
                    return@withContext "" to next
                }
                if (!isSiteHost(next)) {
                    lastHost = next.logHost()
                    Log.w(TAG, "detail: bounced to foreign host $lastHost (attempt ${attempt + 1})")
                    break
                }
                referer = current
                current = next
            }
        }
        throw IOException("Site blocked the request (redirected to ${lastHost.ifBlank { "unknown" }})")
    }

    suspend fun detail(code: String): Result<CandidShinyDetail> = runCatching {
        val (html, finalUrl) = fetchDetailPage(code)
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
        private const val MAX_REDIRECTS = 6
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun instance(): CandidShinyRepo = SiteObjectsEntryPoint.get(applicationContext).candidShinyRepo()
    }
}
