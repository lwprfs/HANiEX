package com.yenaly.han1meviewer.SitesHub.Thotvid.common

object ThotvidConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.thotvidBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.THOTVID,
            listOf("thotvid.com"),
        )

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/?filter=latest"),
        Section("most-viewed", "Most Viewed", "/?filter=most-viewed"),
        Section("popular", "Popular", "/?filter=popular"),
        Section("longest", "Longest", "/?filter=longest"),
        Section("random", "Random", "/?filter=random"),
    )

    val ORDERS: List<Section> = listOf(
        Section("latest", "Latest", "?filter=latest"),
        Section("most-viewed", "Most Viewed", "?filter=most-viewed"),
        Section("popular", "Popular", "?filter=popular"),
        Section("longest", "Longest", "?filter=longest"),
        Section("random", "Random", "?filter=random"),
    )

    /**
     * MODELS = the site's "Actors" pages (`/actor/<slug>/`), CATEGORIES = `/category/<slug>/`.
     * Tags only exist as a cloud of links, so they are reachable from a video page but have no grid.
     */
    enum class EntityKind(val key: String, val listPath: String, val itemSegment: String) {
        MODELS("actors", "/actors/", "actor"),
        CATEGORIES("categories", "/categories/", "category");

        val itemRegex: Regex = Regex("""^/$itemSegment/([^/?#]+)/?$""")

        companion object {
            fun fromKey(key: String?): EntityKind =
                entries.firstOrNull { it.key == key } ?: MODELS
        }
    }

    enum class SearchType { VIDEOS }

    /** Video pages are single-segment WordPress slugs: `/<slug>/`. */
    private val RESERVED = setOf(
        "category", "categories", "tag", "tags", "actor", "actors", "author", "page",
        "wp-content", "wp-admin", "wp-json", "my-profile", "feed", "search",
    )

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun withQuery(path: String, query: String): String {
        if (query.isEmpty()) return path
        val q = query.removePrefix("?")
        return if (path.contains('?')) "$path&$q" else "$path?$q"
    }

    /** Category / actor / tag pages are already video listings. */
    fun listingPathFor(path: String): String {
        val clean = path.substringBefore('?').substringBefore('#')
        return if (clean.endsWith("/")) clean else "$clean/"
    }

    fun searchUrl(query: String, @Suppress("UNUSED_PARAMETER") type: SearchType = SearchType.VIDEOS): String {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return "$BASE_URL/?s=$encoded"
    }

    /** The code of a video is its slug. */
    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#').trim('/')
        if (clean.isEmpty() || '/' in clean) return null
        if (clean in RESERVED) return null
        return clean
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull() ?: url
        return codeFromPath(path)
    }

    fun videoUrl(code: String): String = "$BASE_URL/${code.trim('/')}/"

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }
}
