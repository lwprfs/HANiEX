package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageHostInterceptor
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsDetail
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsListPage
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.parser.StrawberryFieldsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import dagger.Lazy

@Singleton
class StrawberryFieldsRepo @Inject constructor(
    private val strawberryFieldsNetwork: Lazy<StrawberryFieldsNetwork>,
    private val imageHostInterceptor: StrawberryFieldsImageHostInterceptor,
) {

    private val detailCache = object : LinkedHashMap<String, StrawberryFieldsDetail>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, StrawberryFieldsDetail>?) =
            size > 12
    }

    private val covers = ConcurrentHashMap<String, String>()

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = strawberryFieldsNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    private suspend fun postMirror(pageUrl: String, fields: Map<String, String>, mirrorId: String): String =
        withContext(Dispatchers.IO) {
            val body = FormBody.Builder().apply {
                fields.forEach { (name, value) -> add(name, value) }
                add("mirror", mirrorId)
            }.build()
            val request = Request.Builder()
                .url(pageUrl)
                .header("Origin", StrawberryFieldsConstants.BASE_URL)
                .header("Referer", pageUrl)
                .post(body)
                .build()
            strawberryFieldsNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                resp.body.string()
            }
        }

    suspend fun page(url: String): Result<StrawberryFieldsListPage> = runCatching {
        val html = fetchHtml(url)
        withContext(Dispatchers.Default) { StrawberryFieldsParser.parseListPage(html) }
            .also { page -> page.cards.forEach { covers[it.slug] = it.coverUrl } }
    }

    suspend fun detail(slug: String, mirrorId: String? = null): Result<StrawberryFieldsDetail> = runCatching {
        val url = StrawberryFieldsConstants.postUrl(slug)
        var detail = parse(fetchHtml(url), slug, url)
        if (mirrorId != null && mirrorId != detail.mirrorId) {
            detail = parse(postMirror(url, detail.formFields, mirrorId), slug, url)
        }
        imageHostInterceptor.register(detail.photos, detail.thumbs)
        detail.related.forEach { covers.putIfAbsent(it.slug, it.coverUrl) }
        val cover = detail.coverUrl.ifBlank { covers[slug].orEmpty() }
            .ifBlank { detail.models.firstOrNull()?.let { modelAvatar(it.path) }.orEmpty() }
        detail.copy(coverUrl = cover)
    }.onSuccess { d -> synchronized(detailCache) { detailCache[slug] = d } }

    private fun modelAvatar(modelPath: String): String =
        "${StrawberryFieldsConstants.BASE_URL}/models.img/${modelPath.substringAfter("id=")}.jpg"

    private suspend fun parse(html: String, slug: String, url: String): StrawberryFieldsDetail =
        withContext(Dispatchers.Default) {
            StrawberryFieldsParser.parseDetail(html, slug, url) ?: throw IOException("Could not read post")
        }

    suspend fun embedFor(detail: StrawberryFieldsDetail, mirrorId: String): String {
        val html = postMirror(detail.pageUrl, detail.formFields, mirrorId)
        return StrawberryFieldsParser.parseEmbed(html) ?: throw IOException("Host has no player")
    }

    suspend fun detailCached(slug: String): Result<StrawberryFieldsDetail> {
        val hit = synchronized(detailCache) { detailCache[slug] }
        return if (hit != null) Result.success(hit) else detail(slug)
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryFieldsRepo = SiteObjectsEntryPoint.get(applicationContext).strawberryFieldsRepo()
    }
}
