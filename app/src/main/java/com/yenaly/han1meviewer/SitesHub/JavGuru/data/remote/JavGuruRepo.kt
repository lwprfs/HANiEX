package com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote

import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruDetail
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruIndexPage
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruListPage
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.parser.JavGuruParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object JavGuruRepo {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = JavGuruNetwork.service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int, sortQuery: String = ""): Result<JavGuruListPage> =
        runCatching {
            withContext(Dispatchers.Default) {
                if (path.trimEnd('/') == JavGuruConstants.RANK_PATH) {
                    if (page > 1) {
                        JavGuruListPage(emptyList(), false)
                    } else {
                        JavGuruParser.parseRankPage(
                            fetchHtml(JavGuruConstants.listUrl(path, 1))
                        )
                    }
                } else {
                    JavGuruParser.parseListPage(
                        fetchHtml(JavGuruConstants.listUrl(path, page, sortQuery))
                    )
                }
            }
        }

    suspend fun index(path: String, page: Int): Result<JavGuruIndexPage> = runCatching {
        withContext(Dispatchers.Default) {
            JavGuruParser.parseIndexPage(fetchHtml(JavGuruConstants.listUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<JavGuruListPage> = runCatching {
        withContext(Dispatchers.Default) {
            JavGuruParser.parseListPage(fetchHtml(JavGuruConstants.searchUrl(query, page)))
        }
    }

    suspend fun detail(code: String): Result<JavGuruDetail> = runCatching {
        withContext(Dispatchers.Default) {
            val html = runCatching { fetchHtml(JavGuruConstants.videoUrl(code)) }
                .getOrElse { fetchHtml("${JavGuruConstants.BASE_URL}/?p=$code") }
            JavGuruParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
    }
}
