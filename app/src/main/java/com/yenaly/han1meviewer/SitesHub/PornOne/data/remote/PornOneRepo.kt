package com.yenaly.han1meviewer.SitesHub.PornOne.data.remote

import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneShort
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneDetail
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneEntityPage
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneListPage
import com.yenaly.han1meviewer.SitesHub.PornOne.data.parser.PornOneParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class PornOneRepo @Inject constructor(
    private val pornOneNetwork: Lazy<PornOneNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = pornOneNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<PornOneListPage> = runCatching {
        withContext(Dispatchers.Default) { PornOneParser.parseListPage(fetchHtml(url)) }
    }

    suspend fun entities(url: String, kind: PornOneConstants.EntityKind): Result<PornOneEntityPage> =
        runCatching {
            withContext(Dispatchers.Default) { PornOneParser.parseEntityPage(fetchHtml(url), kind, url) }
        }

    suspend fun detail(code: String): Result<PornOneDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(PornOneConstants.videoUrl(code))
            PornOneParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        parsed.sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            pornOneNetwork.get().rememberStreamReferer(code, it)
        }
        parsed
    }

    suspend fun shorts(): Result<List<PornOneShort>> = runCatching {
        withContext(Dispatchers.Default) {
            PornOneParser.parseShorts(fetchHtml(PornOneConstants.BASE_URL + "/shorts/"))
        }
    }

    companion object {
        fun instance(): PornOneRepo = SiteObjectsEntryPoint.get(applicationContext).pornOneRepo()
    }
}
