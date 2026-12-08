package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeDetail
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeListPage
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.parser.CosplayPornTubeParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class CosplayPornTubeRepo @Inject constructor(
    private val cosplayPornTubeNetwork: Lazy<CosplayPornTubeNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = cosplayPornTubeNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<CosplayPornTubeListPage> = runCatching {
        withContext(Dispatchers.Default) { CosplayPornTubeParser.parseListPage(fetchHtml(url)) }
    }

    suspend fun detail(code: String): Result<CosplayPornTubeDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(CosplayPornTubeConstants.videoUrl(code))
            CosplayPornTubeParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        parsed.sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            cosplayPornTubeNetwork.get().rememberStreamReferer(code, it)
        }
        parsed
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): CosplayPornTubeRepo = SiteObjectsEntryPoint.get(applicationContext).cosplayPornTubeRepo()
    }
}
