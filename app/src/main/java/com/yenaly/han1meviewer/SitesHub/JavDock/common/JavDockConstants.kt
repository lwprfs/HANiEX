package com.yenaly.han1meviewer.SitesHub.JavDock.common

object JavDockConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.javDockBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.JAVDOCK,
            listOf("javdock.com"),
        )

    /** Origin of the iframe player; the HLS hosts check Origin/Referer against it. */
    const val PLAYER_ORIGIN = "https://video.javdock.com"

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("censored", "Censored", "/category/censored/"),
        Section("uncensored", "Uncensored", "/category/uncensored/"),
        Section("decensored", "Decensored", "/category/decensored/"),
        Section("amateur", "Amateur", "/category/amateur/"),
        Section("censored-top", "Censored: Most viewed", "/category/censored/filter/most-viewed/"),
        Section("uncensored-top", "Uncensored: Most viewed", "/category/uncensored/filter/most-viewed/"),
    )

    /** Sort options of a listing; [path] is the suffix appended to the listing path. */
    val ORDERS: List<Section> = listOf(
        Section("latest", "Latest", ""),
        Section("viewed", "Most viewed", "filter/most-viewed/"),
    )

    enum class EntityKind(val key: String, val listPath: String, val itemSegment: String) {
        PORNSTARS("pornstars", "/pornstars/", "pornstar"),
        STUDIOS("studios", "/studios/", "studio"),
        CATEGORIES("categories", "/categories/", "category");

        val itemRegex: Regex = Regex("""^/$itemSegment/([^/?#]+)(?:/[^?#]*)?$""")

        companion object {
            fun fromKey(key: String?): EntityKind =
                entries.firstOrNull { it.key == key } ?: PORNSTARS
        }
    }

    /** Links may carry a junk version prefix such as `/v10/`; it is not part of the real path. */
    private val VERSION_PREFIX = Regex("""^/v\d+(?=/)""")
    private val VIDEO_PATH = Regex("""^/video/([^/?#]+)/?$""")
    private val PAGE_SUFFIX = Regex("""/page/(\d+)/?$""")

    fun stripVersion(path: String): String = path.replace(VERSION_PREFIX, "")

    fun cleanPath(urlOrPath: String): String {
        val raw = if (urlOrPath.startsWith("http://") || urlOrPath.startsWith("https://")) {
            runCatching { java.net.URI(urlOrPath).rawPath }.getOrNull().orEmpty()
        } else urlOrPath.substringBefore('?').substringBefore('#')
        return stripVersion(raw.ifBlank { "/" })
    }

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    /** Path of the Nth page of a listing path (`/category/x/` -> `/category/x/page/2/`). */
    fun pagePath(path: String, page: Int): String {
        val base = path.replace(PAGE_SUFFIX, "").trimEnd('/') + "/"
        return if (page <= 1) base else "${base}page/$page/"
    }

    fun pageOf(urlOrPath: String): Int =
        PAGE_SUFFIX.find(cleanPath(urlOrPath))?.groupValues?.get(1)?.toIntOrNull() ?: 1

    fun withOrder(path: String, order: Section): String {
        val base = path.replace(Regex("""/filter/[^/]+/?$"""), "").trimEnd('/') + "/"
        return base + order.path
    }

    fun orderOf(path: String): Section =
        ORDERS.firstOrNull { it.path.isNotEmpty() && path.contains("/${it.path}") }
            ?: ORDERS.first()

    fun searchUrl(query: String): String {
        val slug = query.trim().replace(Regex("""\s+"""), " ").replace("/", " ")
        val encoded = java.net.URLEncoder.encode(slug, "UTF-8").replace("+", "%20")
        return "$BASE_URL/search/$encoded/"
    }

    fun codeFromPath(path: String): String? {
        val m = VIDEO_PATH.find(cleanPath(path)) ?: return null
        return runCatching { java.net.URLDecoder.decode(m.groupValues[1], "UTF-8") }
            .getOrDefault(m.groupValues[1])
    }

    fun codeFromUrl(url: String): String? = codeFromPath(url)

    fun videoUrl(code: String): String =
        "$BASE_URL/video/${java.net.URLEncoder.encode(code, "UTF-8").replace("+", "%20")}/"

    /** Display form of a slug code, e.g. `mida-844-sub` -> `MIDA-844`. */
    private val JAV_CODE_REGEX = Regex("""^(\d{0,3}[A-Za-z]{2,7})-(\d{2,5})""")

    fun displayCode(code: String): String {
        val m = JAV_CODE_REGEX.find(code) ?: return code
        return "${m.groupValues[1].uppercase()}-${m.groupValues[2]}"
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }
}
