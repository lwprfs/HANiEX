package com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidDetail
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidEntityPage
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidListPage
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.parser.ThotvidParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class ThotvidRepo @Inject constructor(
    private val thotvidNetwork: Lazy<ThotvidNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = thotvidNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<ThotvidListPage> = runCatching {
        withContext(Dispatchers.Default) { ThotvidParser.parseListPage(fetchHtml(url)) }
    }

    suspend fun entities(url: String, kind: ThotvidConstants.EntityKind): Result<ThotvidEntityPage> =
        runCatching {
            withContext(Dispatchers.Default) { ThotvidParser.parseEntityPage(fetchHtml(url), kind) }
        }

    suspend fun detail(code: String): Result<ThotvidDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(ThotvidConstants.videoUrl(code))
            ThotvidParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        parsed.sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            thotvidNetwork.get().rememberStreamReferer(code, it)
        }
        parsed
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): ThotvidRepo = SiteObjectsEntryPoint.get(applicationContext).thotvidRepo()
    }
}
