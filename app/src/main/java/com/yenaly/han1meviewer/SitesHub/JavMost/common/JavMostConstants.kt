package com.yenaly.han1meviewer.SitesHub.JavMost.common

import java.net.URLEncoder

object JavMostConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.javMostBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.JAVMOST,
            listOf("javmost.ws"),
        )

    /** Items per page served by the site (both HTML page 1 and the JSON pager). */
    const val PAGE_SIZE = 24

    /** Default path of the player endpoint, re-read from the video page when it changes. */
    const val DEFAULT_PLAYER_ENDPOINT = "ri3123o235r"

    val QUALITIES = listOf("1080p", "720p", "480p", "360p")
    const val DEFAULT_QUALITY = "720p"

    /**
     * A listing is identified by the site's own (type, group) pair, e.g. (category, censor),
     * (star, Yua Kamizono), (release, new), (topview, none).
     */
    data class Section(val key: String, val title: String, val type: String, val group: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "release", "new"),
        Section("topview", "Top Viewed", "topview", "none"),
        Section("topmonth", "Top This Month", "topmonth", "none"),
        Section("rating", "Top Rated", "rating", "all"),
        Section("censored", "Censored", "category", "censor"),
        Section("uncensored", "Uncensored", "category", "uncensor"),
        Section("all", "All", "category", "all"),
    )

    /** Types whose page URL has no group segment. */
    private val GROUPLESS_TYPES = setOf("topview", "topmonth")

    /** Types accepted by the site's JSON pager (showlist2). */
    val ENTITY_TYPES = setOf("category", "star", "maker", "director", "code")

    fun encodeSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    /** First page of a listing, served as HTML. */
    fun listUrl(type: String, group: String): String =
        if (type in GROUPLESS_TYPES) "$BASE_URL/$type/"
        else "$BASE_URL/$type/${encodeSegment(group)}/"

    /** Pages 2+ of a listing, served as JSON by the site's infinite-scroll pager. */
    fun pagerUrl(type: String, group: String, page: Int): String =
        "$BASE_URL/showlist2/${encodeSegment(group)}/$page/$type/"

    fun searchUrl(query: String): String = "$BASE_URL/search/${encodeSegment(query)}/"

    fun searchPagerUrl(query: String, page: Int): String = pagerUrl("search", query, page)

    fun videoUrl(code: String): String = "$BASE_URL/${encodeSegment(code)}/"

    private val RESERVED = setOf(
        "category", "star", "maker", "director", "code", "search", "release", "topview",
        "topmonth", "rating", "random", "allcategory", "allcode", "alldirector", "allmaker",
        "pornstar", "showlist2", "showliststar", "showlistcate", "showlistsearch", "assets",
        "build", "updateview", "page",
    )

    /** Accepts `id:CODE`, a javmost video URL, or a bare JAV code such as `PBD-428`. */
    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (text.startsWith("id:", ignoreCase = true)) {
            return text.substring(3).trim().trim('/').takeIf { it.isNotEmpty() }
        }
        if (text.startsWith("http://") || text.startsWith("https://")) {
            val uri = runCatching { java.net.URI(text.replace(" ", "%20")) }.getOrNull() ?: return null
            val host = uri.host.orEmpty().lowercase()
            if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
            val first = uri.path.orEmpty().trim('/').substringBefore('/')
            if (first.isEmpty() || first.lowercase() in RESERVED) return null
            return java.net.URLDecoder.decode(first, "UTF-8")
        }
        return null
    }
}
