package com.yenaly.han1meviewer.SitesHub.JavMost.data.remote

import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostDetail
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostListPage
import com.yenaly.han1meviewer.SitesHub.JavMost.data.parser.JavMostParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object JavMostRepo {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = JavMostNetwork.service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    private suspend fun fetchJson(url: String): String = withContext(Dispatchers.IO) {
        val response = JavMostNetwork.service.getAjax(url, "XMLHttpRequest")
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    /** Page 1 is HTML, pages 2+ come from the site's JSON infinite-scroll pager. */
    suspend fun listing(type: String, group: String, page: Int): Result<JavMostListPage> =
        runCatching {
            withContext(Dispatchers.Default) {
                if (page <= 1) {
                    JavMostParser.parseListPage(fetchHtml(JavMostConstants.listUrl(type, group)))
                } else {
                    JavMostParser.parseJsonPage(
                        fetchJson(JavMostConstants.pagerUrl(type, group, page)), page
                    )
                }
            }
        }

    suspend fun search(query: String, page: Int): Result<JavMostListPage> = runCatching {
        withContext(Dispatchers.Default) {
            if (page <= 1) {
                JavMostParser.parseListPage(fetchHtml(JavMostConstants.searchUrl(query)))
            } else {
                JavMostParser.parseJsonPage(
                    fetchJson(JavMostConstants.searchPagerUrl(query, page)), page
                )
            }
        }
    }

    suspend fun detail(code: String): Result<JavMostDetail> = runCatching {
        withContext(Dispatchers.Default) {
            val html = fetchHtml(JavMostConstants.videoUrl(code))
            JavMostParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
    }
}
