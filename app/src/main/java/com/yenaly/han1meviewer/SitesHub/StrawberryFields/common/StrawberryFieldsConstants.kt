package com.yenaly.han1meviewer.SitesHub.StrawberryFields.common

import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URLEncoder

object StrawberryFieldsConstants {

    val BASE_URL: String
        get() = Preferences.strawberryFieldsBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = SiteNetworkPrefs.knownHosts(SiteType.STRAWBERRYFIELDS, listOf("strawberry-fields.org"))

    val PHOTO_COLUMN_OPTIONS = listOf(2, 3, 4)
    const val DEFAULT_PHOTO_COLUMNS = 3

    const val PREFIX_GALLERY = "g~"
    const val PREFIX_VIDEO = "v~"
    const val PREFIX_MODEL = "m~"

    data class Section(
        val key: String,
        val title: String,
        val path: String,
    )

    val SECTION_SETS = Section("sets", "Image Sets", "galleries.php")
    val SECTION_VIDEOS = Section("videos", "Videos", "videos.php")
    val SECTION_MODELS = Section("models", "Models", "models.php")
    val SECTION_TRENDING_SETS =
        Section("trending-sets", "Trending Sets", "galleries.php?list_filter=trending")
    val SECTION_TRENDING_VIDEOS =
        Section("trending-videos", "Trending Videos", "videos.php?list_filter=trending")
    val SECTION_TOP_SETS =
        Section("top-sets", "Top Voted Sets", "galleries.php?list_filter=all&list_sort=votes")
    val SECTION_TOP_VIDEOS =
        Section("top-videos", "Top Voted Videos", "videos.php?list_filter=all&list_sort=votes")
    val SECTION_TOP_MODELS =
        Section("top-models", "Top Voted Models", "models.php?list_filter=all&list_sort=votes")

    val HOME_SECTIONS: List<Section> = listOf(
        SECTION_SETS, SECTION_VIDEOS, SECTION_TRENDING_SETS, SECTION_TRENDING_VIDEOS,
        SECTION_TOP_SETS, SECTION_TOP_VIDEOS, SECTION_MODELS,
    )

    fun pageUrl(path: String): String =
        if (path.startsWith("http://") || path.startsWith("https://")) path
        else "$BASE_URL/${path.trimStart('/')}"

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")

    fun searchPath(section: Section, query: String): String =
        "${section.path}?list_search=${encode(query)}"

    fun studioPath(name: String, video: Boolean): String =
        searchPath(if (video) SECTION_VIDEOS else SECTION_SETS, name.replace(' ', '_'))

    fun modelPath(id: String, videos: Boolean = false): String =
        "model.php?id=${encode(id)}" + if (videos) "&list_type=videos" else ""

    fun postUrl(slug: String): String {
        val (page, id) = when {
            slug.startsWith(PREFIX_VIDEO) -> "video.php" to slug.removePrefix(PREFIX_VIDEO)
            slug.startsWith(PREFIX_MODEL) -> "model.php" to slug.removePrefix(PREFIX_MODEL)
            else -> "gallery.php" to slug.removePrefix(PREFIX_GALLERY)
        }
        return "$BASE_URL/$page?id=${encode(id)}"
    }

    /** Turns "gallery.php?id=X" (relative or absolute) into a card slug. */
    fun slugFromHref(href: String): String? {
        val prefix = when {
            href.contains("gallery.php?id=") -> PREFIX_GALLERY
            href.contains("video.php?id=") -> PREFIX_VIDEO
            href.contains("model.php?id=") -> PREFIX_MODEL
            else -> return null
        }
        val raw = href.substringAfter("?id=").substringBefore("&list_").trim()
        if (raw.isEmpty()) return null
        val id = if (raw.contains('%')) {
            runCatching { java.net.URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8") }.getOrDefault(raw)
        } else raw
        return prefix + id
    }

    fun titleFromSlug(slug: String): String =
        slug.substringAfter('~').replace("__", " - ").replace('_', ' ')
            .replace(Regex("\\s+"), " ").trim(' ', '-')

    fun parsePostReference(input: String): String? {
        val url = input.trim().toHttpUrlOrNull() ?: return null
        if (HOSTNAME.none { url.host == it || url.host.endsWith(".$it") }) return null
        val id = url.queryParameter("id")?.takeIf { it.isNotBlank() } ?: return null
        return when (url.pathSegments.lastOrNull()) {
            "gallery.php" -> PREFIX_GALLERY + id
            "video.php" -> PREFIX_VIDEO + id
            "model.php" -> PREFIX_MODEL + id
            else -> null
        }
    }
}
