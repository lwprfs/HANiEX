package com.yenaly.han1meviewer.SitesHub.XFetish.common

object XFetishConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.xfetishBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.XFETISH,
            listOf("x-fetish.tube"),
        )

    data class Section(val key: String, val title: String, val path: String)

    /** Home chips. `/video/` is the site's own "Videos" menu entry, `/free/?by=duration` its "Longest" button. */
    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/video/"),
        Section("longest", "Longest", "/free/?by=duration"),
    )

    /**
     * Index pages that list entities. Models open a video list, albums open the gallery screen.
     * `itemRegex` is matched against the card link path.
     */
    enum class EntityKind(val key: String, val listPath: String, val itemRegex: Regex) {
        MODELS("models", "/models/", Regex("""^/models/([^/?#]+)/?$""")),
        ALBUMS("albums", "/albums/", Regex("""^/albums/(\d+)/([^/?#]+)/?$"""));

        companion object {
            fun fromKey(key: String?): EntityKind =
                entries.firstOrNull { it.key == key } ?: MODELS
        }
    }

    enum class SearchType { VIDEOS }

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun listingPathFor(path: String): String {
        val clean = path.substringBefore('?').substringBefore('#')
        return if (clean.endsWith("/")) clean else "$clean/"
    }

    /** Verified search form: `GET /search/?q=<query>`. */
    fun searchUrl(query: String, @Suppress("UNUSED_PARAMETER") type: SearchType = SearchType.VIDEOS): String {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return "$BASE_URL/search/?q=$encoded"
    }

    // A video code is "<id>-<slug>" (e.g. 767837-veronica-obando-pretty-feet...), the page is /video/<id>/<slug>/.
    // An album code uses the same shape and maps to /albums/<id>/<slug>/.
    private val CODE_REGEX = Regex("""^(\d+)-([A-Za-z0-9._~%-]+)$""")
    private val VIDEO_PATH = Regex("""^/video/(\d+)/([^/?#]+)/?$""")
    private val ALBUM_PATH = Regex("""^/albums/(\d+)/([^/?#]+)/?$""")

    fun videoCodeFromPath(path: String): String? {
        val m = VIDEO_PATH.matchEntire(path.substringBefore('?').substringBefore('#')) ?: return null
        return "${m.groupValues[1]}-${m.groupValues[2]}"
    }

    fun albumCodeFromPath(path: String): String? {
        val m = ALBUM_PATH.matchEntire(path.substringBefore('?').substringBefore('#')) ?: return null
        return "${m.groupValues[1]}-${m.groupValues[2]}"
    }

    private fun pathOfUrl(url: String): String =
        runCatching { java.net.URI(url).path }.getOrNull() ?: url

    fun codeFromUrl(url: String): String? = videoCodeFromPath(pathOfUrl(url))

    fun albumCodeFromUrl(url: String): String? = albumCodeFromPath(pathOfUrl(url))

    fun videoUrl(code: String): String {
        val m = CODE_REGEX.matchEntire(code.trim()) ?: return "$BASE_URL/video/${code.trim('/')}/"
        return "$BASE_URL/video/${m.groupValues[1]}/${m.groupValues[2]}/"
    }

    fun albumUrl(code: String): String {
        val m = CODE_REGEX.matchEntire(code.trim()) ?: return "$BASE_URL/albums/${code.trim('/')}/"
        return "$BASE_URL/albums/${m.groupValues[1]}/${m.groupValues[2]}/"
    }

    fun albumMoreUrl(code: String, from: Int): String =
        albumUrl(code) +
            "?mode=async&function=get_block&block_id=album_view_album_view&load=more&from=$from"

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }
}
