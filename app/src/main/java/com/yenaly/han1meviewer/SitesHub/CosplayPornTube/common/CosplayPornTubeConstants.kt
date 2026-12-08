package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common

object CosplayPornTubeConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.cosplayPornTubeBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.COSPLAYPORNTUBE,
            listOf("cosplayporntube.com"),
        )

    data class Section(val key: String, val title: String, val path: String)

    /** Home tabs (path is relative to the site root). */
    val SECTIONS: List<Section> = listOf(
        Section("trending", "Trending", "/"),
        Section("newest", "Newest", "/?orderby=date"),
        Section("popular", "Most Popular", "/?orderby=views"),
    )

    /** Sort options available on every listing page (`?orderby=`). Trending is the site default. */
    val ORDERS: List<Section> = listOf(
        Section("trending", "Trending", ""),
        Section("newest", "Newest", "?orderby=date"),
        Section("popular", "Most Popular", "?orderby=views"),
    )

    data class BrowsePage(val title: String, val path: String)

    val CATEGORY_PAGES: List<BrowsePage> = listOf(
        BrowsePage("Anime", "/category/anime/"),
        BrowsePage("Comics", "/category/comics/"),
        BrowsePage("Fantasy", "/category/fantasy/"),
        BrowsePage("Gaming", "/category/gaming/"),
        BrowsePage("Sci-Fi", "/category/sci-fi/"),
        BrowsePage("Uniform", "/category/uniform/"),
    )

    val MEDIA_PAGES: List<BrowsePage> = listOf(
        BrowsePage("Overwatch", "/media/overwatch/"),
        BrowsePage("League of Legends", "/media/league-of-legends/"),
        BrowsePage("Fortnite", "/media/fortnite/"),
        BrowsePage("Attack on Titan", "/media/attack-on-titan/"),
        BrowsePage("Game of Thrones", "/media/game-of-thrones/"),
        BrowsePage("Naruto", "/media/naruto/"),
        BrowsePage("Dragon Ball", "/media/dragon-ball/"),
        BrowsePage("My Hero Academia", "/media/my-hero-academia/"),
        BrowsePage("Pokemon", "/media/pokemon/"),
        BrowsePage("Star Wars", "/media/star-wars/"),
    )

    val CHARACTER_PAGES: List<BrowsePage> = listOf(
        BrowsePage("Nurse", "/character/nurse/"),
        BrowsePage("School Uniform", "/character/schoolgirl/"),
        BrowsePage("Maid", "/character/maid/"),
        BrowsePage("Police", "/character/police/"),
        BrowsePage("Bunny", "/character/bunny/"),
        BrowsePage("Neko", "/character/neko/"),
        BrowsePage("Harley Quinn", "/character/harley-quinn/"),
        BrowsePage("2B", "/character/2b/"),
        BrowsePage("Wonder Woman", "/character/wonder-woman/"),
        BrowsePage("Rem", "/character/rem/"),
        BrowsePage("Princess Leia", "/character/princess-leia/"),
        BrowsePage("Sakura", "/character/sakura/"),
        BrowsePage("Hinata Hyuga", "/character/hinata-hyuga/"),
        BrowsePage("D.Va", "/character/d-va/"),
        BrowsePage("Nezuko", "/character/nezuko/"),
        BrowsePage("Velma", "/character/velma/"),
        BrowsePage("Mitsuri Kanroji", "/character/mitsuri-kanroji/"),
        BrowsePage("Mikasa", "/character/mikasa/"),
    )

    val TAG_PAGES: List<BrowsePage> = listOf(
        BrowsePage("Parody", "/tag/parody/"),
        BrowsePage("NSFW Cosplay", "/tag/nsfw-cosplay/"),
        BrowsePage("Big Tits", "/tag/big-tits/"),
        BrowsePage("Ass", "/tag/ass/"),
        BrowsePage("Busty", "/tag/busty/"),
        BrowsePage("Blowjob", "/tag/blowjob/"),
        BrowsePage("Asian", "/tag/asian/"),
        BrowsePage("Lesbian", "/tag/lesbian/"),
        BrowsePage("Ahegao", "/tag/ahegao/"),
        BrowsePage("Amateur", "/tag/amateur/"),
    )

    /** Video pages look like `/video/<slug>/`; the slug is the video code. */
    private val VIDEO_PATH = Regex("""^/video/([^/?#]+)/?$""")

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun withQuery(path: String, query: String): String {
        if (query.isEmpty()) return path
        val q = query.removePrefix("?")
        return if (path.contains('?')) "$path&$q" else "$path?$q"
    }

    /** WordPress search: `/?s=<keywords>` (the site's own search form is a GET form with field `s`). */
    fun searchUrl(query: String): String {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return "$BASE_URL/?s=$encoded"
    }

    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#')
        return VIDEO_PATH.find(clean)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull() ?: url
        return codeFromPath(path)
    }

    fun videoUrl(code: String): String = "$BASE_URL/video/$code/"

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }
}
