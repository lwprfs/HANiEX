package com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsCategory
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsDetail
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsListPage
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.parser.CamCapsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class CamCapsRepo @Inject constructor(
    private val camCapsNetwork: Lazy<CamCapsNetwork>,
    private val camCapsStreamResolver: Lazy<CamCapsStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = camCapsNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<CamCapsListPage> = runCatching {
        // `/` is one block page with no pagination.
        if (path.trim() == "/" && page > 1) return@runCatching CamCapsListPage(emptyList(), false)
        withContext(Dispatchers.Default) {
            val parsed = CamCapsParser.parseListPage(fetchHtml(CamCapsConstants.pagedUrl(path, page)))
            if (path.trim() == "/") parsed.copy(hasNext = false) else parsed
        }
    }

    /** `GET /search/videos/<query>` (the site's POST form redirects to it); `?page=N` for paging. */
    suspend fun search(query: String, page: Int, order: String = ""): Result<CamCapsListPage> = runCatching {
        val path = CamCapsConstants.searchPath(query) + order
        withContext(Dispatchers.Default) {
            CamCapsParser.parseListPage(fetchHtml(CamCapsConstants.pagedUrl(path, page)))
        }
    }

    suspend fun categories(): Result<List<CamCapsCategory>> = runCatching {
        withContext(Dispatchers.Default) {
            CamCapsParser.parseCategories(fetchHtml(CamCapsConstants.CATEGORIES_URL))
        }
    }

    suspend fun detail(code: String): Result<CamCapsDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(CamCapsConstants.videoUrl(code))
            CamCapsParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val sources = withContext(Dispatchers.IO) {
            camCapsStreamResolver.get().resolve(parsed.embeds, parsed.pageUrl)
        }
        sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            camCapsNetwork.get().rememberStreamReferer(code, it)
        }
        parsed.copy(sources = sources)
    }

    companion object {
        fun instance(): CamCapsRepo = SiteObjectsEntryPoint.get(applicationContext).camCapsRepo()
    }
}
