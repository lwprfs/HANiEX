package com.yenaly.han1meviewer.util.net

import com.yenaly.han1meviewer.HANIME_MEDIA_CDN_HOST

object CoverUrls {
    private const val SECURE_PARAM = "secure="

    private val MIRROR_MEDIA_PATH = Regex("^/\\d+,[^/]+/(image/.+)$")

    fun stableCacheKey(url: String?): String? {
        if (url.isNullOrBlank() || !url.contains(SECURE_PARAM)) return null
        val noQuery = url.substringBefore('?')
        val schemeEnd = noQuery.indexOf("://")
        if (schemeEnd < 0 || !noQuery.startsWith("http")) return noQuery
        val authorityEnd = noQuery.indexOf('/', schemeEnd + 3)
        if (authorityEnd < 0) return noQuery
        val path = noQuery.substring(authorityEnd)
        val canonicalPath = MIRROR_MEDIA_PATH.matchEntire(path)?.groupValues?.get(1)?.let { "/$it" } ?: path
        return "https://$HANIME_MEDIA_CDN_HOST$canonicalPath"
    }

    fun isExpired(url: String?, nowMillis: Long): Boolean {
        val expirySeconds = expirySeconds(url) ?: return false
        return expirySeconds * 1000L <= nowMillis
    }

    private fun expirySeconds(url: String?): Long? {
        if (url.isNullOrBlank()) return null
        val secureIndex = url.indexOf(SECURE_PARAM)
        if (secureIndex < 0) return null
        val value = url.substring(secureIndex + SECURE_PARAM.length).substringBefore('&')
        return value.substringAfterLast(',', "").toLongOrNull()?.takeIf { it > 0 }
    }
}
