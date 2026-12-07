package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlAlbumPage
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlCategory
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlListPage
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.parser.BlinkgirlParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object BlinkgirlRepo {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = BlinkgirlNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun list(url: String): Result<BlinkgirlListPage> = runCatching {
        val html = fetchHtml(url)
        withContext(Dispatchers.Default) { BlinkgirlParser.parseListPage(html) }
    }

    suspend fun search(query: String): Result<BlinkgirlListPage> =
        list(BlinkgirlConstants.searchUrl(query))

    suspend fun album(code: String): Result<BlinkgirlAlbumPage> = runCatching {
        val html = fetchHtml(BlinkgirlConstants.albumUrl(code))
        withContext(Dispatchers.Default) {
            BlinkgirlParser.parseAlbum(html, code) ?: throw IOException("Could not read album page")
        }
    }

    suspend fun categories(): Result<List<BlinkgirlCategory>> = runCatching {
        val html = fetchHtml(BlinkgirlConstants.categoryUrl(""))
        withContext(Dispatchers.Default) { BlinkgirlParser.parseCategories(html) }
    }
}
