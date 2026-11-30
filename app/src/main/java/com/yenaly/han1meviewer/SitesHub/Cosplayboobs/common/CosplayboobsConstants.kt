package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common

import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs
import java.net.URLEncoder

object CosplayboobsConstants {

    val BASE_URL: String
        get() = Preferences.cosplayboobsBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = SiteNetworkPrefs.knownHosts(SiteType.COSPLAYBOOBS, listOf("cosplayboobs.com"))

    const val STREAM_HOST = "ososedki.com"
    val STREAM_ORIGIN: String get() = BASE_URL
    val STREAM_REFERER: String get() = "$BASE_URL/"

    val QUALITIES = listOf("auto")
    const val DEFAULT_QUALITY = "auto"

    val PHOTO_COLUMN_OPTIONS = listOf(2, 3, 4)
    const val DEFAULT_PHOTO_COLUMNS = 3

    const val SLUG_ALBUM = "album-"
    const val SLUG_VIDEO = "video-"

    enum class SectionKind { POSTS, TERMS }

    data class Section(
        val key: String,
        val title: String,
        val path: String,
        val kind: SectionKind = SectionKind.POSTS,
    ) {
        val collectTerms: Boolean get() = kind == SectionKind.TERMS
    }

    val SECTION_LATEST = Section("latest", "Latest", "")
    val SECTION_TOP = Section("top", "Top", "/top")
    val SECTION_VIDEOS = Section("video", "Videos", "/tube")
    val SECTION_EXPLORE = Section("explore", "Categories", "/#categories", SectionKind.TERMS)

    val HOME_SECTIONS: List<Section> = listOf(
        SECTION_LATEST,
        SECTION_TOP,
        SECTION_VIDEOS,
        Section("cosplay", "Cosplay", "/category/cosplay"),
        Section("asian", "Asian", "/category/asian"),
        Section("thots", "Thots", "/category/thots"),
        Section("tiktok", "TikTok", "/category/tiktok"),
        Section("erotic", "Erotic", "/category/erotic"),
    )

    val PAGES_SECTIONS: List<Section> = listOf(
        SECTION_TOP,
        SECTION_VIDEOS,
        SECTION_EXPLORE,
    )

    fun isExplorePath(path: String): Boolean = path.contains("#categories")

    fun pageUrl(path: String): String {
        val clean = path.trim().substringBefore('#')
        if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
        return if (clean.isEmpty() || clean == "/") "$BASE_URL/" else BASE_URL + "/" + clean.trimStart('/')
    }

    fun pagedUrl(path: String, page: Int): String {
        if (path.startsWith("/search?") || path.startsWith("search?")) {
            val raw = path.substringAfter("search=").substringBefore('&')
            val query = runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
            return searchUrl(query, page)
        }
        val first = pageUrl(path)
        if (page <= 1) return first
        val sep = if (first.contains('?')) "&" else "?"
        return "$first${sep}page=$page"
    }

    fun categoryPath(slug: String) = "/category/$slug"
    fun modelPath(slug: String) = "/model/$slug"
    fun cosplayPath(slug: String) = "/cosplay/$slug"

    fun searchUrl(query: String, page: Int = 1): String {
        val q = URLEncoder.encode(query, "UTF-8")
        return if (page <= 1) "$BASE_URL/search?search=$q" else "$BASE_URL/search?search=$q&page=$page"
    }

    fun albumSlug(id: String) = SLUG_ALBUM + id
    fun videoSlug(id: String) = SLUG_VIDEO + id

    fun isVideoSlug(slug: String) = slug.startsWith(SLUG_VIDEO)

    fun slugId(slug: String): String = slug.substringAfter('-')

    fun postUrl(slug: String): String {
        val id = slugId(slug)
        return if (isVideoSlug(slug)) "$BASE_URL/video/$id" else "$BASE_URL/album/$id"
    }

    fun slugFromPath(path: String): String? {
        val segments = path.split('/').filter { it.isNotBlank() }
        if (segments.size != 2) return null
        val id = segments[1]
        if (id.isEmpty() || !id.all { it.isDigit() }) return null
        return when (segments[0].lowercase()) {
            "album" -> albumSlug(id)
            "video" -> videoSlug(id)
            else -> null
        }
    }

    fun parsePostReference(input: String): String? {
        val text = input.trim()
        if (text.isEmpty()) return null
        if (text.startsWith("http://") || text.startsWith("https://")) {
            val uri = runCatching { java.net.URI(text) }.getOrNull() ?: return null
            val host = uri.host.orEmpty().lowercase()
            if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
            return slugFromPath(uri.path.orEmpty())
        }
        return null
    }
}
