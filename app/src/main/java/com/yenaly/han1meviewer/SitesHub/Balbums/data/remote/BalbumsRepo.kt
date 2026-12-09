package com.yenaly.han1meviewer.SitesHub.Balbums.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsAlbumPage
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFile
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFileKind
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsListPage
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsMedia
import com.yenaly.han1meviewer.SitesHub.Balbums.data.parser.BalbumsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import dagger.Lazy

/**
 * Listing (balbums.st) and content (bunkr.cr) access.
 *
 * A bunkr file is shown in three steps: the `/f/<slug>` page names the CDN file (`jsCDN`), the
 * signer returns a `{token, ex}` pair for its path, and the signed URL is only accepted with
 * bunkr as Referer and Origin (`BalbumsNetwork.mediaHeaders`).
 */
@Singleton
class BalbumsRepo @Inject constructor(
    private val balbumsNetwork: Lazy<BalbumsNetwork>,
) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Signed links by file slug; dropped shortly before their token expires. */
    private val mediaCache = ConcurrentHashMap<String, BalbumsMedia>()

    /** Thumbnail URL -> item code, so a thumbnail the server no longer has can be replaced. */
    private val thumbOwners = ConcurrentHashMap<String, String>()

    private suspend fun fetchText(url: String, headers: Map<String, String>? = null): String =
        withContext(Dispatchers.IO) {
            val service = balbumsNetwork.get().service
            val response = if (headers == null) service.get(url) else service.getWithHeaders(url, headers)
            if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
            response.body()?.string().orEmpty()
        }

    // ---- Listing --------------------------------------------------------------------------

    suspend fun list(url: String): Result<BalbumsListPage> = runCatching {
        val body = fetchText(url)
        withContext(Dispatchers.Default) {
            if (BalbumsConstants.isLiveUrl(url)) BalbumsParser.parseLive(body)
            else BalbumsParser.parseListPage(body)
        }.also { page ->
            page.items.forEach { if (it.coverUrl.isNotBlank()) thumbOwners[it.coverUrl] = it.videoCode }
        }
    }

    // ---- Albums ---------------------------------------------------------------------------

    suspend fun album(code: String, page: Int): Result<BalbumsAlbumPage> = runCatching {
        val html = fetchText(BalbumsConstants.albumUrl(code, page))
        withContext(Dispatchers.Default) {
            BalbumsParser.parseAlbum(html, code, page)
                ?: throw IOException("Could not read album page")
        }.also { parsed ->
            parsed.files.forEach {
                if (it.thumbUrl.isNotBlank()) thumbOwners[it.thumbUrl] = BalbumsConstants.fileCode(it.slug)
            }
            if (parsed.coverUrl.isNotBlank()) thumbOwners.putIfAbsent(parsed.coverUrl, code)
        }
    }

    /**
     * A usable picture for a thumbnail that failed to load (the CDN answers 404 for some of
     * them): the signed full image of the file, or of the album's first photo. `null` when there
     * is nothing better, e.g. a video whose preview is gone.
     */
    suspend fun fallbackImageUrl(failedUrl: String): String? {
        val code = thumbOwners[failedUrl] ?: return null
        return runCatching {
            if (BalbumsConstants.isAlbumCode(code)) {
                val first = album(code, 1).getOrThrow()
                val photo = first.files.firstOrNull { it.kind == BalbumsFileKind.IMAGE }
                    ?: return@runCatching null
                media(BalbumsConstants.fileCode(photo.slug)).getOrThrow().url
            } else {
                val media = media(code).getOrThrow()
                if (media.kind == BalbumsFileKind.IMAGE) media.url
                else media.posterUrl?.takeIf { it != failedUrl }
            }
        }.getOrNull()
    }

    /** Every file of the album, all pages. [first] is page 1 (already loaded by the caller). */
    suspend fun allFiles(code: String, first: BalbumsAlbumPage): List<BalbumsFile> {
        val files = LinkedHashMap<String, BalbumsFile>()
        first.files.forEach { files[it.slug] = it }
        for (p in 2..minOf(first.totalPages, MAX_PAGES)) {
            val page = album(code, p).getOrNull() ?: album(code, p).getOrNull() ?: continue
            page.files.forEach { files.putIfAbsent(it.slug, it) }
        }
        return files.values.toList()
    }

    // ---- Files ----------------------------------------------------------------------------

    /** Resolves `f/<slug>` to a playable, signed [BalbumsMedia]. */
    suspend fun media(code: String): Result<BalbumsMedia> = runCatching {
        val slug = BalbumsConstants.idOf(code)
        mediaCache[slug]?.let { cached ->
            if (cached.expiresAtMs - System.currentTimeMillis() > EXPIRY_MARGIN_MS) return@runCatching cached
        }
        val pageUrl = BalbumsConstants.fileUrl(code)
        val html = fetchText(pageUrl)
        val page = withContext(Dispatchers.Default) { BalbumsParser.parseFilePage(html, slug) }
            ?: throw IOException("Could not read file page")
        val cdn = page.cdnUrl ?: throw IOException("This file cannot be streamed")
        val signed = sign(cdn)
        BalbumsMedia(
            slug = slug,
            name = page.name,
            sizeText = page.sizeText,
            kind = page.kind,
            url = signed.url,
            mime = page.mime,
            posterUrl = page.posterUrl,
            pageUrl = pageUrl,
            albumCode = page.albumCode,
            expiresAtMs = signed.expiresAtMs,
        ).also { mediaCache[slug] = it }
    }

    private class Signed(val url: String, val expiresAtMs: Long)

    private suspend fun sign(cdnUrl: String): Signed {
        val path = withContext(Dispatchers.Default) {
            runCatching { java.net.URI(cdnUrl).path }.getOrNull()
        }?.takeIf { it.isNotBlank() } ?: throw IOException("Bad media link")
        val signUrl = BalbumsConstants.SIGN_URL.toHttpUrl().newBuilder()
            .addQueryParameter("path", path)
            .build()
            .toString()
        val body = fetchText(signUrl, balbumsNetwork.get().mediaHeaders())
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw IOException("Signing failed")
        val token = obj["token"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull }
        val ex = obj["ex"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.longOrNull }
        if (token.isNullOrBlank() || ex == null) throw IOException("Signing failed")
        val signed = cdnUrl.toHttpUrl().newBuilder()
            .setQueryParameter("token", token)
            .setQueryParameter("ex", ex.toString())
            .build()
            .toString()
        return Signed(signed, ex * 1000L)
    }

    /**
     * The stream the playlist downloader should fetch for [code]: the file itself, or the first
     * video of an album.
     */
    suspend fun streamFor(code: String): BalbumsMedia? {
        val fileCode = if (BalbumsConstants.isAlbumCode(code)) {
            val first = album(code, 1).getOrThrow()
            val video = first.files.firstOrNull { it.kind == BalbumsFileKind.VIDEO }
                ?: allFiles(code, first).firstOrNull { it.kind == BalbumsFileKind.VIDEO }
                ?: return null
            BalbumsConstants.fileCode(video.slug)
        } else code
        return media(fileCode).getOrThrow().takeIf { it.kind == BalbumsFileKind.VIDEO }
    }

    companion object {
        const val MAX_PAGES = 200
        private const val EXPIRY_MARGIN_MS = 5 * 60 * 1000L

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): BalbumsRepo = SiteObjectsEntryPoint.get(applicationContext).balbumsRepo()
    }
}
