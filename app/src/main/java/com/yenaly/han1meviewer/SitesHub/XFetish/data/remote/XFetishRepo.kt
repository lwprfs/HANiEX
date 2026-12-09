package com.yenaly.han1meviewer.SitesHub.XFetish.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishAlbum
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishDetail
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishEntityPage
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishListPage
import com.yenaly.han1meviewer.SitesHub.XFetish.data.parser.XFetishParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class XFetishRepo @Inject constructor(
    private val xfetishNetwork: Lazy<XFetishNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = xfetishNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<XFetishListPage> = runCatching {
        withContext(Dispatchers.Default) { XFetishParser.parseListPage(fetchHtml(url)) }
    }

    suspend fun entities(url: String, kind: XFetishConstants.EntityKind): Result<XFetishEntityPage> =
        runCatching {
            withContext(Dispatchers.Default) { XFetishParser.parseEntityPage(fetchHtml(url), kind) }
        }

    suspend fun detail(code: String): Result<XFetishDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(XFetishConstants.videoUrl(code))
            XFetishParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        parsed.sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            xfetishNetwork.get().rememberStreamReferer(code, it)
        }
        parsed
    }

    /**
     * Album page plus the "Show more" request: the first page only holds a handful of photos, the
     * async block returns the rest in one response (`data-from` is the next chunk index).
     */
    suspend fun album(code: String): Result<XFetishAlbum> = runCatching {
        withContext(Dispatchers.Default) {
            val html = fetchHtml(XFetishConstants.albumUrl(code))
            val first = XFetishParser.parseAlbum(html, code)
                ?: throw IOException("Could not read album page")
            var photos = first.photos
            var thumbs = first.thumbs
            var from = first.moreFrom
            var guard = 0
            while (from != null && guard++ < 20) {
                val chunk = XFetishParser.parseAlbumChunk(
                    fetchHtml(XFetishConstants.albumMoreUrl(code, from))
                )
                val known = photos.toHashSet()
                val fresh = chunk.photos.indices.filter { chunk.photos[it] !in known }
                if (fresh.isEmpty()) break
                photos = photos + fresh.map { chunk.photos[it] }
                thumbs = thumbs + fresh.map { chunk.thumbs[it] }
                from = if (photos.size >= first.imageCount) null else from + 1
            }
            first.copy(photos = photos, thumbs = thumbs, moreFrom = null)
        }
    }

    companion object {
        fun instance(): XFetishRepo = SiteObjectsEntryPoint.get(applicationContext).xfetishRepo()
    }
}
