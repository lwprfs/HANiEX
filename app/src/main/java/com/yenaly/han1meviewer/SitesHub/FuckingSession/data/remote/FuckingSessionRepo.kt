package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionDetail
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionListPage
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.parser.FuckingSessionParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class FuckingSessionRepo @Inject constructor(
    private val fuckingSessionNetwork: Lazy<FuckingSessionNetwork>,
    private val fuckingSessionStreamResolver: Lazy<FuckingSessionStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = fuckingSessionNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<FuckingSessionListPage> = runCatching {
        withContext(Dispatchers.Default) {
            FuckingSessionParser.parseListPage(fetchHtml(FuckingSessionConstants.pagedUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<FuckingSessionListPage> = runCatching {
        withContext(Dispatchers.Default) {
            FuckingSessionParser.parseListPage(fetchHtml(FuckingSessionConstants.searchUrl(query, page)))
        }
    }

    suspend fun detail(code: String): Result<FuckingSessionDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(FuckingSessionConstants.videoUrl(code))
            FuckingSessionParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val sources = withContext(Dispatchers.IO) {
            fuckingSessionStreamResolver.get().resolve(parsed.embeds, parsed.pageUrl)
        }
        sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            fuckingSessionNetwork.get().rememberStreamReferer(code, it)
        }
        parsed.copy(sources = sources)
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): FuckingSessionRepo = SiteObjectsEntryPoint.get(applicationContext).fuckingSessionRepo()
    }
}
