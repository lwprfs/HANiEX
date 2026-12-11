package com.yenaly.han1meviewer.SitesHub.CamCaps.common

object CamCapsConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.camCapsBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.CAMCAPS,
            listOf("camcaps.tv"),
        )

    /** Player host (XFileSharing-style embed + HLS). Never a first-party host. */
    const val EMBED_HOST = "nowplay.to"

    /** HLS master/segments were requested with `Referer: https://nowplay.to/` + `Origin: https://nowplay.to`. */
    const val STREAM_REFERER = "https://nowplay.to/"

    data class Section(val key: String, val title: String, val path: String)

    /**
     * Home chips. `/` is a one-page mixed block page (no pagination); the other two are
     * paged lists (`?page=N`). `/videos/0dayporn` is what the home page links as "All Videos".
     */
    val SECTIONS: List<Section> = listOf(
        Section("home", "Home", "/"),
        Section("hd", "HD Videos", "/videos/0dayporn"),
        Section("fans", "Fans", "/search/videos/onlyfans"),
    )

    /** Sort tabs: `?o=mr|mv|tr` and `?type=featured` (query appended to the list path). */
    val ORDERS: List<Section> = listOf(
        Section("all", "All", ""),
        Section("new", "New", "?o=mr"),
        Section("viewed", "Most viewed", "?o=mv"),
        Section("rated", "Top rated", "?o=tr"),
        Section("featured", "Featured", "?type=featured"),
    )

    private val RESERVED_SEGMENTS = setOf(
        "videos", "categories", "tags", "search", "login", "signup", "user", "ajax", "blog",
        "media", "templates", "images", "embed", "captcha", "logout", "cdn-cgi",
    )

    /** `/video/{numericId}/{slug}`: the numeric id is the unique code. */
    private val VIDEO_PATH_REGEX = Regex("""^/video/(\d+)(?:/([A-Za-z0-9._~%-]+))?/?$""")

    private val EMBED_ID_REGEX = Regex(
        """(?:https?:)?//(?:[A-Za-z0-9-]+\.)*nowplay\.to/(?:emb|e/|embed-|d/)([A-Za-z0-9]+)""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * `path` may already hold a query (`/videos/anal?o=mv`). Page 1 is the path itself,
     * page N appends `page=N` with `?` or `&`.
     */
    fun pagedUrl(path: String, page: Int): String {
        val clean = path.trim().let { if (it.startsWith("/")) it else "/$it" }
        val base = if (clean.startsWith("http")) clean else BASE_URL + clean
        if (page <= 1) return base
        val sep = if ('?' in base) '&' else '?'
        return "$base${sep}page=$page"
    }

    /** `GET /search/videos/<query>` (the POST form redirects here). Query is path-encoded. */
    fun searchPath(query: String): String =
        "/search/videos/" + java.net.URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")

    val CATEGORIES_URL: String
        get() = "$BASE_URL/categories"

    val HOME_URL: String
        get() = "$BASE_URL/"

    fun categoryPath(slug: String): String = "/videos/$slug"

    fun prettyCategory(slug: String): String =
        slug.split('-').joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }

    /** Numeric id of `/video/364332/some-slug` or null. */
    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#')
        val m = VIDEO_PATH_REGEX.matchEntire(clean) ?: return null
        return m.groupValues[1]
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val code = codeFromPath(path) ?: return null
        rememberSlug(code, VIDEO_PATH_REGEX.matchEntire(path.substringBefore('?'))?.groupValues?.get(2))
        return code
    }

    fun slugFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        return VIDEO_PATH_REGEX.matchEntire(path)?.groupValues?.get(2)?.takeIf { it.isNotBlank() }
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }

    /** id -> slug seen on cards / deep links (the slug is cosmetic but kept for the detail url). */
    private val slugs = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun rememberSlug(code: String, slug: String?) {
        if (slug.isNullOrBlank()) return
        if (slugs.size > 4000) slugs.clear()
        slugs[code] = slug
    }

    /**
     * Detail url from a code. Uses the slug remembered from a card / link when known; without
     * it `/video/{id}` is requested (UNVERIFIED that the server accepts a slug-less url).
     */
    fun videoUrl(code: String): String {
        val slug = slugs[code]
        return if (slug.isNullOrBlank()) "$BASE_URL/video/$code" else "$BASE_URL/video/$code/$slug"
    }

    fun embedIdOf(url: String): String? = EMBED_ID_REGEX.find(url)?.groupValues?.get(1)

    fun embedUrl(id: String): String = "https://$EMBED_HOST/emb$id"

    /** Embed urls (`https://nowplay.to/emb<code>`) found in page HTML, also JSON/percent escaped. */
    fun findEmbedUrls(html: String): List<String> {
        val text = html.replace("\\/", "/")
            .replace("%3A", ":", ignoreCase = true)
            .replace("%2F", "/", ignoreCase = true)
        return EMBED_ID_REGEX.findAll(text)
            .map { embedUrl(it.groupValues[1]) }
            .distinct()
            .toList()
    }

    /** `1.2K views` -> `1.2K`; `187 views` -> `187`. */
    fun cleanViews(text: String): String =
        text.replace("views", "", ignoreCase = true).replace("view", "", ignoreCase = true).trim()

    fun isReservedSegment(segment: String): Boolean = segment.lowercase() in RESERVED_SEGMENTS
}
