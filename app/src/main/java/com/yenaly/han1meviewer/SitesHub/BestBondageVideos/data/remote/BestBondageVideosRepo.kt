package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosConstants
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model.BestBondageVideosDetail
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model.BestBondageVideosListPage
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.parser.BestBondageVideosParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class BestBondageVideosRepo @Inject constructor(
    private val bestBondageVideosNetwork: Lazy<BestBondageVideosNetwork>,
    private val bestBondageVideosStreamResolver: Lazy<BestBondageVideosStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = bestBondageVideosNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<BestBondageVideosListPage> = runCatching {
        withContext(Dispatchers.Default) {
            BestBondageVideosParser.parseListPage(fetchHtml(BestBondageVideosConstants.pagedUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<BestBondageVideosListPage> = runCatching {
        withContext(Dispatchers.Default) {
            BestBondageVideosParser.parseListPage(fetchHtml(BestBondageVideosConstants.searchUrl(query, page)))
        }
    }

    suspend fun detail(code: String): Result<BestBondageVideosDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(BestBondageVideosConstants.videoUrl(code))
            BestBondageVideosParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val sources = withContext(Dispatchers.IO) {
            bestBondageVideosStreamResolver.get().resolve(parsed.embeds, parsed.pageUrl)
        }
        sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            bestBondageVideosNetwork.get().rememberStreamReferer(code, it)
        }
        parsed.copy(sources = sources)
    }

    companion object {
        fun instance(): BestBondageVideosRepo = SiteObjectsEntryPoint.get(applicationContext).bestBondageVideosRepo()
    }
}
