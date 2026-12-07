package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockDetail
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockEntityPage
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockListPage
import com.yenaly.han1meviewer.SitesHub.JavDock.data.parser.JavDockParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object JavDockRepo {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = JavDockNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<JavDockListPage> = runCatching {
        withContext(Dispatchers.Default) { JavDockParser.parseListPage(fetchHtml(url), url) }
    }

    suspend fun entities(url: String, kind: JavDockConstants.EntityKind): Result<JavDockEntityPage> =
        runCatching {
            withContext(Dispatchers.Default) {
                JavDockParser.parseEntityPage(fetchHtml(url), kind, url)
            }
        }

    suspend fun detail(code: String): Result<JavDockDetail> = runCatching {
        withContext(Dispatchers.Default) {
            val html = fetchHtml(JavDockConstants.videoUrl(code))
            JavDockParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
    }
}
