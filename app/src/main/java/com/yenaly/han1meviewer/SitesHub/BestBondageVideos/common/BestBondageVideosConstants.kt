package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common

object BestBondageVideosConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.bestBondageVideosBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.BESTBONDAGEVIDEOS,
            listOf("bestbondagevideos.com"),
        )

    data class Section(val key: String, val title: String, val path: String)

    /** Home chips: the front page plus the two categories from the site menu. */
    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/"),
        Section("bondage", "Bondage", "/category/bondage"),
        Section("bondage-sex", "Bondage Sex", "/category/bondage-sex-2"),
    )

    data class Tag(val slug: String, val title: String) {
        val path: String get() = "/tag/$slug"
    }

    /** Tags published on the site's own /tags/ page. */
    val TAGS: List<Tag> = listOf(
        Tag("anal-hook", "Anal Hook"),
        Tag("armbinder", "Armbinder"),
        Tag("asian", "Asian"),
        Tag("ball-gag", "Ball Gag"),
        Tag("ball-tie", "Ball Tie"),
        Tag("belts", "Belts"),
        Tag("big-tits", "Big Tits"),
        Tag("bit-gag", "Bit Gag"),
        Tag("blindfold", "Blindfold"),
        Tag("blond", "Blond"),
        Tag("blowjob", "Blowjob"),
        Tag("bondage", "Bondage"),
        Tag("brunette", "Brunette"),
        Tag("cage", "Cage"),
        Tag("chains", "Chains"),
        Tag("chair-tied", "Chair Tied"),
        Tag("chicken-wing-tie", "Chicken Wing Tie"),
        Tag("cleave-gag", "Cleave Gag"),
        Tag("collar", "Collar"),
        Tag("cosplay", "Cosplay"),
        Tag("dark-hair", "Dark Hair"),
        Tag("dental-gag", "Dental Gag"),
        Tag("device-bondage", "Device Bondage"),
        Tag("dungeon", "Dungeon"),
        Tag("ebony", "Ebony"),
        Tag("enema", "Enema"),
        Tag("extreme", "Extreme"),
        Tag("feet", "Feet"),
        Tag("foot-gagged", "Foot Gagged"),
        Tag("foot-worship", "Foot Worship"),
        Tag("forced-orgasm", "Forced Orgasm"),
        Tag("frogtie", "Frogtie"),
        Tag("fucked", "Fucked"),
        Tag("gagged", "Gagged"),
        Tag("gangbang", "Gangbang"),
        Tag("handcuffs", "Handcuffs"),
        Tag("harness-gag", "Harness Gag"),
        Tag("hd-porn", "HD Porn"),
        Tag("hogtie", "Hogtie"),
        Tag("hood", "Hood"),
        Tag("humiliation", "Humiliation"),
        Tag("kidnapping", "Kidnapping"),
        Tag("latex", "Latex"),
        Tag("latina", "Latina"),
        Tag("leather", "Leather"),
        Tag("lezdom", "Lezdom"),
        Tag("maid", "Maid"),
        Tag("maledom", "Maledom"),
        Tag("mask", "Mask"),
        Tag("metal", "Metal"),
        Tag("milf", "MILF"),
        Tag("mummified", "Mummified"),
        Tag("muscular", "Muscular"),
        Tag("muzzle-gag", "Muzzle Gag"),
        Tag("nose-hook", "Nose Hook"),
        Tag("nude", "Nude"),
        Tag("outdoors", "Outdoors"),
        Tag("panel-gag", "Panel Gag"),
        Tag("penis-gag", "Penis Gag"),
        Tag("petite", "Petite"),
        Tag("pump-gag", "Pump Gag"),
        Tag("redhead", "Redhead"),
        Tag("reverse-prayer", "Reverse Prayer"),
        Tag("ring-gag", "Ring Gag"),
        Tag("rope", "Rope"),
        Tag("rope-gag", "Rope Gag"),
        Tag("russian", "Russian"),
        Tag("self-bondage", "Self-Bondage"),
        Tag("slave", "Slave"),
        Tag("spider-gag", "Spider Gag"),
        Tag("spread-eagle", "Spread Eagle"),
        Tag("straitjacket", "Straitjacket"),
        Tag("strapon", "Strapon"),
        Tag("strappado", "Strappado"),
        Tag("strapped-down", "Strapped Down"),
        Tag("suspension", "Suspension"),
        Tag("tape-gagged", "Tape Gagged"),
        Tag("tape-tied", "Tape Tied"),
        Tag("tickling", "Tickling"),
        Tag("torture", "Torture"),
        Tag("transgender", "Transgender"),
        Tag("water", "Water"),
        Tag("wrap-gag", "Wrap Gag"),
        Tag("wrestling", "Wrestling"),
        Tag("ziptie", "Ziptie"),
    )

    private val RESERVED_SEGMENTS = setOf(
        "category", "tag", "tags", "page", "author", "search", "feed", "comments", "about",
        "contact-us", "dmca", "18-u-s-c-2257", "wp-content", "wp-admin", "wp-includes", "wp-json",
        "wp-login.php", "xmlrpc.php", "sitemap.xml", "sitemap_index.xml", "robots.txt",
    )

    fun pagedUrl(path: String, page: Int): String {
        val clean = path.substringBefore('?').trim('/').trim()
        val root = if (clean.isEmpty()) "$BASE_URL/" else "$BASE_URL/$clean/"
        return if (page <= 1) root else "${root}page/$page/"
    }

    fun searchUrl(query: String, page: Int): String {
        val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return if (page <= 1) "$BASE_URL/?s=$q" else "$BASE_URL/page/$page/?s=$q"
    }

    /** A video page is a single-segment slug (`/<slug>/`); categories, tags and pages are not. */
    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val segments = path.split('/').filter { it.isNotBlank() }
        if (segments.size != 1) return null
        val slug = segments[0]
        if (slug.lowercase() in RESERVED_SEGMENTS || '.' in slug) return null
        return slug
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }

    fun videoUrl(code: String): String = "$BASE_URL/$code/"
}
