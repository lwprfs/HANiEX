package com.yenaly.han1meviewer.SitesHub.JavGuru.common

import java.net.URLEncoder

object JavGuruConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.javGuruBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.JAVGURU,
            listOf("jav.guru"),
        )

    /** Thumbnails are served from separate CDN hosts (cdn.javguru.cc, cdn.javnorth.com). */
    val IMAGE_HOST_SUFFIXES = listOf("javguru.cc", "javnorth.com")

    val QUALITIES = listOf("1080p", "720p", "480p", "360p")
    const val DEFAULT_QUALITY = "720p"

    /** Path of the "most watched" ranking page (a single, non paginated list). */
    const val RANK_PATH = "/most-watched-rank"

    data class Section(val key: String, val title: String, val path: String) {
        val sortable: Boolean get() = path.startsWith("/category/")
    }

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", ""),
        Section("popular", "Most Watched", RANK_PATH),
        Section("jav", "JAV", "/category/jav"),
        Section("subs", "English Subbed", "/category/english-subbed"),
        Section("decensored", "Decensored", "/category/decensored"),
        Section("uncensored", "Uncensored", "/category/jav-uncensored"),
        Section("amateur", "Amateur", "/category/amateur"),
        Section("fc2", "FC2", "/category/fc2"),
        Section("4k", "4K", "/category/4k"),
        Section("1080p", "1080p", "/category/1080p"),
        Section("idol", "Idol", "/category/idol"),
        Section("vr", "VR", "/category/vr-av"),
    )

    data class Sort(val key: String, val title: String, val query: String)

    val SORTS: List<Sort> = listOf(
        Sort("recent", "Recent", ""),
        Sort("views-monthly", "Views (month)", "orderby=views-monthly&order=DESC"),
        Sort("views", "Views", "orderby=views&order=DESC"),
        Sort("likes", "Likes", "orderby=likes&order=DESC"),
        Sort("likes-monthly", "Likes (month)", "orderby=likes-monthly&order=DESC"),
        Sort("comments", "Comments", "orderby=comment_count&order=DESC"),
        Sort("release", "Release date", "orderby=rdate&order=DESC"),
    )

    /** URL folders that can be browsed as a paginated list. */
    val ENTITY_TYPES = setOf(
        "actress", "actor", "maker", "studio", "director", "tag", "category", "series",
    )

    fun encodeSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun entityPath(type: String, group: String): String = "/$type/${encodeSegment(group)}"

    /** [path] has no trailing slash ("" = site root). */
    fun listUrl(path: String, page: Int, sortQuery: String = ""): String {
        val clean = path.trimEnd('/')
        val base = if (page <= 1) "$BASE_URL$clean/" else "$BASE_URL$clean/page/$page/"
        return if (sortQuery.isBlank()) base else "$base?$sortQuery"
    }

    fun searchUrl(query: String, page: Int): String {
        val q = URLEncoder.encode(query, "UTF-8")
        return if (page <= 1) "$BASE_URL/?s=$q" else "$BASE_URL/page/$page/?s=$q"
    }

    /** The WordPress permalink is `/<id>/<slug>/`; `/<id>/` redirects to it. */
    fun videoUrl(code: String): String = "$BASE_URL/$code/"

    private val VIDEO_ID_REGEX = Regex("""^/(\d{3,})(?:/|$)""")

    fun videoIdFromPath(path: String): String? =
        VIDEO_ID_REGEX.find(path)?.groupValues?.get(1)

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (text.startsWith("id:", ignoreCase = true)) {
            return text.substring(3).trim().trim('/').takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        }
        if (text.startsWith("http://") || text.startsWith("https://")) {
            val uri = runCatching { java.net.URI(text.replace(" ", "%20")) }.getOrNull() ?: return null
            val host = uri.host.orEmpty().lowercase()
            if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
            return videoIdFromPath(uri.rawPath.orEmpty())
        }
        return null
    }
}
