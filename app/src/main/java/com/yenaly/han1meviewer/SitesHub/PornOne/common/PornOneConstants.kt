package com.yenaly.han1meviewer.SitesHub.PornOne.common

object PornOneConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.pornOneBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.PORNONE,
            listOf("pornone.com"),
        )

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/"),
        Section("amateur", "Amateur", "/amateur/"),
        Section("amateur-today", "Amateur Today", "/amateur/today/"),
        Section("gorgeous", "Gorgeous Favorites", "/gorgeous/favorites/"),
        Section("sister-week", "Sister This Week", "/sister/week/"),
    )

    /** Filter suffixes a category listing accepts. */
    val ORDERS: List<Section> = listOf(
        Section("all", "All", ""),
        Section("today", "Today", "today/"),
        Section("week", "This Week", "week/"),
        Section("favorites", "Favorites", "favorites/"),
        Section("favorites-week", "Favorites This Week", "favorites/week/"),
    )

    private val RESERVED = setOf(
        "shorts", "pornstars", "categories", "channels", "channel", "search", "login", "register",
        "confirm", "profile", "upload", "submitted", "favorite", "myvideos", "playlist",
        "subscriptions", "allsubscriptions", "subscriptions_stars", "user", "delete", "ajax",
        "images", "js", "assets", "newest", "gay", "shemale",
        "de", "nl", "au", "es", "ar", "mx", "fr", "it", "pt", "se", "jp",
    )

    enum class EntityKind(val key: String, val listPath: String, val itemRegex: Regex) {
        MODELS("pornstars", "/pornstars/", Regex("""^/[a-z0-9-]+-porn-videos-\d+/?$""")),
        CATEGORIES("categories", "/categories/", Regex("""^/[a-z0-9_-]+/?$"""));

        companion object {
            fun fromKey(key: String?): EntityKind =
                entries.firstOrNull { it.key == key } ?: MODELS
        }
    }

    private val VIDEO_PATH = Regex("""^/([a-z0-9-]+)/([^/?#]+)/(\d{1,9})/?$""")
    private val CATEGORY_PATH = Regex("""^/([a-z0-9-]+)/(?:(?:today|week|favorites|favorites/week)/)?$""")

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    /** Category slug of a category listing path (with or without a filter), else null. */
    fun categoryOf(path: String): String? =
        CATEGORY_PATH.find(path)?.groupValues?.get(1)?.takeIf { it !in RESERVED }

    fun listingPathFor(path: String): String =
        path.substringBefore('?').substringBefore('#').trimEnd('/') + "/"

    fun searchUrl(query: String): String =
        "$BASE_URL/search?q=" + java.net.URLEncoder.encode(query.trim(), "UTF-8")

    /** Video code is "id_tag_slug": the page URL needs all three parts. */
    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#')
        val (tag, slug, id) = VIDEO_PATH.find(clean)?.destructured ?: return null
        if (tag in RESERVED) return null
        return "${id}_${tag}_$slug"
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull() ?: url
        return codeFromPath(path)
    }

    fun idOf(code: String): String = code.substringBefore('_')

    fun videoUrl(code: String): String {
        val parts = code.split('_', limit = 3)
        return if (parts.size == 3) "$BASE_URL/${parts[1]}/${parts[2]}/${parts[0]}/" else "$BASE_URL/"
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }
}
