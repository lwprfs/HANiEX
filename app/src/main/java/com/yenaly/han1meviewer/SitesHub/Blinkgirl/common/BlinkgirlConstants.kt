package com.yenaly.han1meviewer.SitesHub.Blinkgirl.common

import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs
import java.net.URLEncoder

object BlinkgirlConstants {

    val BASE_URL: String
        get() = Preferences.blinkgirlBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = SiteNetworkPrefs.knownHosts(SiteType.BLINKGIRL, listOf("blinkgirl.com"))

    private val IMAGE_HOST_SUFFIXES = listOf("blinkgirl.com")

    private val AD_HOST_PARTS = listOf(
        "magsrv.com", "googletagmanager.com", "google-analytics.com", "doubleclick.net",
        "exoclick.com", "trafficjunky.com", "juicyads.com",
    )

    fun isAdHost(host: String): Boolean {
        val h = host.lowercase()
        return AD_HOST_PARTS.any { h == it || h.endsWith(".$it") }
    }

    fun isImageHost(host: String): Boolean {
        val h = host.lowercase()
        return !isAdHost(h) && IMAGE_HOST_SUFFIXES.any { h == it || h.endsWith(".$it") }
    }

    fun isSiteHost(host: String): Boolean {
        val h = host.lowercase()
        return HOSTNAME.any { h == it || h.endsWith(".$it") }
    }

    val REFERER: String get() = "$BASE_URL/"

    data class Category(val key: String, val title: String, val path: String)

    val CATEGORIES: List<Category> = listOf(
        Category("new", "New", "/new/"),
        Category("popular", "Popular", "/popular/"),
        Category("chinese", "Chinese", "/category/chinese/"),
        Category("korean", "Korean", "/category/korean/"),
        Category("japanese", "Japanese", "/category/japanese/"),
        Category("cosplay", "Cosplay", "/category/cosplay/"),
        Category("ai-girl", "AI Girl", "/category/ai-girl/"),
        Category("ai-refined", "AI Refined", "/category/ai-refined/"),
        Category("chinese-popular", "Chinese Popular", "/chinese-popular/"),
        Category("korean-popular", "Korean Popular", "/korean-popular/"),
        Category("japanese-popular", "Japanese Popular", "/japanese-popular/"),
        Category("cospay-popular", "Cosplay Popular", "/cospay-popular/"),
        Category("ai-girl-popular", "AI Girl Popular", "/ai-girl-popular/"),
        Category("ai-refined-popular", "AI Refined Popular", "/ai-refined-popular/"),
    )

    fun categoryUrl(path: String): String =
        if (path.isEmpty() || path == "/") "$BASE_URL/" else "$BASE_URL/" + path.trimStart('/')

    fun searchUrl(query: String): String =
        "$BASE_URL/?s=" + URLEncoder.encode(query, "UTF-8")

    fun albumUrl(code: String): String = "$BASE_URL/${code.trim('/')}/"

    private val RESERVED_SLUGS = setOf(
        "new", "popular", "category", "tag", "page", "feed", "about-us", "2257-compliance-statement",
        "dmca-policy", "privacy-policy", "wp-admin", "wp-content", "wp-includes", "wp-json",
        "author", "search", "comments",
    )

    fun albumCodeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url.trim()).rawPath }.getOrNull()
            ?: url.substringBefore('?').substringBefore('#')
        val segments = path.split('/').filter { it.isNotBlank() }
        if (segments.size != 1) return null
        val slug = segments[0]
        val lower = slug.lowercase()
        if (lower in RESERVED_SLUGS || lower.endsWith("-popular") || lower.startsWith("wp-")) return null
        if (lower.contains('.')) return null
        return slug
    }

    fun parseAlbumReference(input: String): String? {
        val text = input.trim()
        if (text.startsWith("http://") || text.startsWith("https://")) {
            val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty()
            if (!isSiteHost(host)) return null
            return albumCodeFromUrl(text)
        }
        return null
    }

    enum class CategoryGroup(val key: String, val title: String) {
        CHINESE("chinese", "Chinese studios"),
        KOREAN("korean", "Korean studios"),
        COSPLAY("cosplay", "Cosplayers"),
        JAPANESE_MODEL("japanese-model", "Japanese models"),
        CHINESE_MODEL("chinese-model", "Chinese models"),
        KOREAN_MODEL("korean-model", "Korean models"),
    }

    fun groupOfCategoryPath(path: String): CategoryGroup? {
        val parts = path.split('/').filter { it.isNotBlank() }
        if (parts.size < 3 || parts[0] != "category") return null
        return when {
            parts[1] == "chinese" -> CategoryGroup.CHINESE
            parts[1] == "korean" -> CategoryGroup.KOREAN
            parts[1] == "cosplay" -> CategoryGroup.COSPLAY
            parts[1] == "model" && parts.size >= 4 -> when (parts[2]) {
                "japanese-model" -> CategoryGroup.JAPANESE_MODEL
                "chinese-model" -> CategoryGroup.CHINESE_MODEL
                "korean-model" -> CategoryGroup.KOREAN_MODEL
                else -> null
            }
            else -> null
        }
    }
}
