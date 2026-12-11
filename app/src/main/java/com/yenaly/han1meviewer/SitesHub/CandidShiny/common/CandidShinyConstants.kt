package com.yenaly.han1meviewer.SitesHub.CandidShiny.common

object CandidShinyConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.candidShinyBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.CANDIDSHINY,
            listOf("candidshiny.com"),
        )

    /** Host that serves the player embed. Pages are parsed with plain HTTP, never in a WebView. */
    const val EMBED_HOST = "streamcash.to"

    /** Stream requests only need the origin root as Referer (no Origin, no cookies). */
    const val STREAM_REFERER = "https://streamcash.to/"

    data class Section(val key: String, val title: String, val path: String)

    /** Aggregate lists (mixed categories). Page 1 = `/best/`, page N = `/best/N`. */
    val SECTIONS: List<Section> = listOf(
        Section("best", "Best", "/best/"),
        Section("new", "New", "/new/"),
        Section("shorts", "Shorts", "/shorts/"),
    )

    /** Sort tabs of a category: `/spycam/` (best) and `/spycam/archive` (latest). */
    val ORDERS: List<Section> = listOf(
        Section("best", "Best", ""),
        Section("latest", "Latest", "/archive"),
    )

    private val RESERVED_SEGMENTS = setOf(
        "new", "best", "history", "categories", "search", "random", "thumbs", "css", "js",
        "icons", "shorts", "archive", "favicon.ico", "t.png", "l.php",
    )

    /** `/{cat}-{ID4}`: category slugs never contain `-`, the id is 4 chars of `[A-Za-z0-9_]`. */
    private val CODE_REGEX = Regex("""^([a-z0-9]+)-([A-Za-z0-9_]{4})$""")

    /**
     * Any streamcash link that carries the video id: the embed page, the HLS url or the poster.
     */
    private val STREAM_ID_REGEX = Regex(
        """(?:https?:)?//(?:[A-Za-z0-9-]+\.)*streamcash\.to/(?:embed|e|v|videos|uploads/thumbnails)/([A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * The embed page itself never repeats its own url, but it declares the id:
     * `<script>window.__videoId="hN6yqI4wZ8";</script>` and the poster
     * `poster="/uploads/thumbnails/hN6yqI4wZ8.jpg"` (relative, so [STREAM_ID_REGEX] misses it).
     * A candidshiny video page redirects straight to that embed, so this is what the app sees.
     */
    private val EMBED_VIDEO_ID_REGEX = Regex(
        """window\.__videoId\s*=\s*["']([A-Za-z0-9_-]+)["']""",
    )
    private val EMBED_POSTER_REGEX = Regex(
        """["'(]/uploads/thumbnails/([A-Za-z0-9_-]+)\.(?:jpe?g|png|webp)""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * `/spycam/` -> page 1 `/spycam/`, page N `/spycam/N` (no trailing slash).
     * `/spycam/archive` -> page 1 `/spycam/archive`, page N `/spycam/archive/N`.
     */
    fun pagedUrl(path: String, page: Int): String {
        val clean = path.substringBefore('?').trim('/')
        if (clean.isEmpty()) return "$BASE_URL/"
        if (page > 1) return "$BASE_URL/$clean/$page"
        val latest = clean == "archive" || clean.endsWith("/archive")
        return if (latest) "$BASE_URL/$clean" else "$BASE_URL/$clean/"
    }

    val SEARCH_URL: String
        get() = "$BASE_URL/search"

    val CATEGORIES_URL: String
        get() = "$BASE_URL/categories/"

    /** `Referer` for first-party page requests. */
    val HOME_URL: String
        get() = "$BASE_URL/"

    /**
     * Cover algorithm from `main_np.js` (verified on 157/157 thumbnails):
     * 4 chars -> `/thumbs/AA/xx/yy.jpg`, 5-6 chars -> `/thumbs/xx/yy/z.jpg`,
     * longer values are used as-is.
     */
    fun coverFromTn(tn: String): String {
        val value = tn.trim()
        if (value.isEmpty()) return ""
        if (value.length > 6) {
            return when {
                value.startsWith("http://") || value.startsWith("https://") -> value
                value.startsWith("//") -> "https:$value"
                value.startsWith("/") -> BASE_URL + value
                else -> "$BASE_URL/$value"
            }
        }
        val prefix = if (value.length < 5) "AA/" else ""
        return "$BASE_URL/thumbs/$prefix${value.chunked(2).joinToString("/")}.jpg"
    }

    fun categoryPath(slug: String): String = "/$slug/"

    fun prettyCategory(slug: String): String =
        slug.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    fun categoryOf(code: String): String = CODE_REGEX.matchEntire(code)?.groupValues?.get(1).orEmpty()

    fun idOf(code: String): String = CODE_REGEX.matchEntire(code)?.groupValues?.get(2).orEmpty()

    /** Title shown when the site gives none (cards carry no title): `Spycam lH8L`. */
    fun fallbackTitle(code: String): String {
        val cat = categoryOf(code)
        val id = idOf(code)
        return if (cat.isEmpty() || id.isEmpty()) code else "${prettyCategory(cat)} $id"
    }

    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#').trim('/')
        if (clean.isEmpty() || '/' in clean) return null
        if (clean.lowercase() in RESERVED_SEGMENTS) return null
        return clean.takeIf { CODE_REGEX.matches(it) }
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        return codeFromPath(path)
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }

    /** Detail pages have no trailing slash: `/spycam-lH8L`. */
    fun videoUrl(code: String): String = "$BASE_URL/${code.trim('/')}"

    fun streamIdOf(url: String): String? = STREAM_ID_REGEX.find(url)?.groupValues?.get(1)

    fun embedUrl(id: String): String = "https://$EMBED_HOST/embed/$id"

    fun hlsUrl(id: String): String = "https://cdn.$EMBED_HOST/videos/$id/index.m3u8"

    /** Embed urls for every streamcash id in the page HTML (also JSON or percent escaped). */
    fun findEmbedUrls(html: String): List<String> {
        val text = html.replace("\\/", "/")
            .replace("%3A", ":", ignoreCase = true)
            .replace("%2F", "/", ignoreCase = true)
        val ids = LinkedHashSet<String>()
        STREAM_ID_REGEX.findAll(text).forEach { ids.add(it.groupValues[1]) }
        // The page is the embed itself (redirect target): take the id it declares.
        EMBED_VIDEO_ID_REGEX.findAll(text).forEach { ids.add(it.groupValues[1]) }
        if (ids.isEmpty()) {
            EMBED_POSTER_REGEX.findAll(text).forEach { ids.add(it.groupValues[1]) }
        }
        return ids.map(::embedUrl)
    }
}
