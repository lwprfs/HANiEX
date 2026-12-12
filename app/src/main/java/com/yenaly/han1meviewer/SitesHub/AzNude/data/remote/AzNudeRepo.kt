package com.yenaly.han1meviewer.SitesHub.AzNude.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeCategory
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeDetail
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeListPage
import com.yenaly.han1meviewer.SitesHub.AzNude.data.parser.AzNudeParser
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class AzNudeRepo @Inject constructor(
    private val azNudeNetwork: Lazy<AzNudeNetwork>,
) {

    @Volatile
    private var cachedCategories: List<AzNudeCategory>? = null

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = azNudeNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<AzNudeListPage> = runCatching {
        val single = AzNudeConstants.isSinglePage(path)
        // celeb / movie / playlist pages have everything inline and no pager
        if (single && page > 1) return@runCatching AzNudeListPage(emptyList(), false)
        withContext(Dispatchers.Default) {
            val html = fetchHtml(AzNudeConstants.pagedUrl(path, page))
            AzNudeParser.parseListPage(html, videosOnly = single)
        }
    }

    /**
     * The site's own search is Google CSE (JavaScript only), so there is no native result page.
     * Search matches the static tag list; free text search is opened on the web by the UI.
     */
    suspend fun search(query: String, page: Int): Result<AzNudeListPage> = runCatching {
        if (page > 1) return@runCatching AzNudeListPage(emptyList(), false)
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val matches = categories().getOrDefault(emptyList()).filter { c ->
            val name = c.name.lowercase()
            words.all { it in name }
        }
        AzNudeListPage(
            items = matches.map { c ->
                HanimeInfo(
                    title = c.name,
                    coverUrl = c.coverUrl,
                    videoCode = AzNudeConstants.entityCode(c.path),
                    uploadTime = c.count.takeIf { it.isNotBlank() },
                    itemType = HanimeInfo.NORMAL,
                )
            },
            hasNext = false,
        )
    }

    suspend fun categories(): Result<List<AzNudeCategory>> = runCatching {
        cachedCategories?.let { return@runCatching it }
        withContext(Dispatchers.Default) {
            AzNudeParser.parseCategories(fetchHtml(AzNudeConstants.BASE_URL + "/"))
        }.also { if (it.isNotEmpty()) cachedCategories = it }
    }

    suspend fun detail(code: String): Result<AzNudeDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(AzNudeConstants.videoUrl(code))
            AzNudeParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        azNudeNetwork.get().rememberStreamReferer(code, AzNudeConstants.STREAM_REFERER)
        parsed
    }

    companion object {
        fun instance(): AzNudeRepo = SiteObjectsEntryPoint.get(applicationContext).azNudeRepo()
    }
}
