package com.yenaly.han1meviewer.SitesHub.AzNude.common

object AzNudeConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.azNudeBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.AZNUDE,
            listOf("aznude.com"),
        )

    /**
     * A browse section. [path] is either a paged prefix (the page url is `$path/{page}.html`)
     * or a single page ending in `.html` (celeb / movie / playlist pages, no pager).
     */
    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("trending", "Trending", "/browse/celebs/trending"),
        Section("videos", "Videos", "/browse/videos/recent"),
        Section("popular", "Popular", "/browse/celebs/popular/days"),
        Section("movies", "Movies", "/browse/movies/updated"),
        Section("playlists", "Playlists", "/browse/playlists/recent"),
    )

    /** The site has no sort options on its list pages. */
    val ORDERS: List<Section> = emptyList()

    /** Referer / Origin the CDN is always called with by the site itself. */
    val STREAM_REFERER: String
        get() = "$BASE_URL/"

    private val RESERVED_SEGMENTS = setOf(
        "browse", "view", "tags", "playlists", "search.html", "embed", "features", "support",
        "cdn-cgi",
    )

    private val VIDEO_ROOTS = setOf("azncdn", "mrskin")

    private const val ENTITY_PREFIX = "@"
    private const val SEP = '~'

    // ---- video codes -------------------------------------------------------------------
    // A video page is /azncdn/{a}/{b}/{clip}.html or /mrskin/{a}/{b}/{clip}.html. The code is
    // the path without the leading slash and ".html", with "/" replaced by "~" so it is safe
    // as a route argument / file name.

    fun pathFromCode(code: String): String = "/" + code.replace(SEP, '/') + ".html"

    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#')
        if (!clean.endsWith(".html")) return null
        val segs = clean.trim('/').removeSuffix(".html").split('/')
        if (segs.size < 2 || segs[0] !in VIDEO_ROOTS) return null
        if (segs.any { it.isBlank() }) return null
        return segs.joinToString(SEP.toString())
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        return codeFromPath(path)
    }

    fun videoUrl(code: String): String = BASE_URL + pathFromCode(code)

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        if (host.startsWith("cdn")) return null
        return codeFromUrl(text)
    }

    // ---- entity pages (celeb / movie / playlist / tag cards shown in grids) ---------------

    fun entityCode(path: String): String =
        ENTITY_PREFIX + path.trim('/').removeSuffix(".html").replace('/', SEP)

    fun isEntityCode(code: String): Boolean = code.startsWith(ENTITY_PREFIX)

    /** Path usable with [pagedUrl]; single pages keep ".html". */
    fun entityPath(code: String): String {
        val raw = code.removePrefix(ENTITY_PREFIX).replace(SEP, '/')
        return if (raw.startsWith("tags/")) "/$raw" else "/$raw.html"
    }

    fun isEntityHref(path: String): Boolean {
        val p = path.substringBefore('?').substringBefore('#')
        return p.startsWith("/view/celeb/") || p.startsWith("/view/movie/") ||
                p.startsWith("/playlists/d/")
    }

    fun isSinglePage(path: String): Boolean = path.trim().endsWith(".html")

    fun pagedUrl(path: String, page: Int): String {
        val clean = path.trim().let { if (it.startsWith("/")) it else "/$it" }
        val base = if (clean.startsWith("http")) clean else BASE_URL + clean
        if (isSinglePage(clean)) return base
        return "${base.trimEnd('/')}/$page.html"
    }

    fun tagPath(tag: String): String = "/tags/vids/$tag"

    fun searchWebUrl(query: String): String =
        "$BASE_URL/search.html?q=" + java.net.URLEncoder.encode(query.trim(), "UTF-8")

    fun prettyTag(slug: String): String =
        slug.split('-', '_').joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }

    fun isReservedSegment(segment: String): Boolean = segment.lowercase() in RESERVED_SEGMENTS

    fun cleanViews(text: String): String =
        text.replace("views", "", ignoreCase = true).replace("view", "", ignoreCase = true).trim()
}
