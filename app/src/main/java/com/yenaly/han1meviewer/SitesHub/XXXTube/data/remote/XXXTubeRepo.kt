package com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.model.XXXTubeDetail
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.model.XXXTubeEntityPage
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.model.XXXTubeListPage
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.parser.XXXTubeParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class XXXTubeRepo @Inject constructor(
    private val xXXTubeNetwork: Lazy<XXXTubeNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = xXXTubeNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<XXXTubeListPage> = runCatching {
        withContext(Dispatchers.Default) { XXXTubeParser.parseListPage(fetchHtml(url)) }
    }

    suspend fun entities(url: String, kind: XXXTubeConstants.EntityKind): Result<XXXTubeEntityPage> =
        runCatching {
            withContext(Dispatchers.Default) { XXXTubeParser.parseEntityPage(fetchHtml(url), kind) }
        }

    suspend fun detail(code: String): Result<XXXTubeDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(XXXTubeConstants.videoUrl(code))
            XXXTubeParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        parsed.sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            xXXTubeNetwork.get().rememberStreamReferer(code, it)
        }
        parsed
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): XXXTubeRepo = SiteObjectsEntryPoint.get(applicationContext).xXXTubeRepo()
    }
}
