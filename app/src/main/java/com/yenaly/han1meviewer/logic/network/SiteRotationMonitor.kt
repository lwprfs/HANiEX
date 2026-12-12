package com.yenaly.han1meviewer.logic.network

import android.util.Log
import com.yenaly.han1meviewer.SiteType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

object SiteRotationMonitor : Interceptor {

    const val TAG = "SiteRotationMonitor"
    private val _proposedSite = MutableStateFlow<String?>(null)

    val proposedSite: StateFlow<String?> = _proposedSite.asStateFlow()

    @Volatile
    private var handled = false

    fun dismiss() {
        handled = true
        _proposedSite.value = null
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        runCatching { check(chain.request().url, response.request.url) }
            .onFailure { Log.w(TAG, "site rotation check failed", it) }
        return response
    }

    private fun check(requestUrl: HttpUrl, finalUrl: HttpUrl) {
        if (handled || _proposedSite.value != null) return
        val configured = SiteNetworkPrefs.baseUrl(SiteType.HANIME).toHttpUrlOrNull() ?: return
        if (requestUrl.origin() != configured.origin()) return
        if (finalUrl.origin() == configured.origin()) return
        _proposedSite.value = finalUrl.replaceAuthorityOf(userConfiguredSiteUrl())
    }

    internal fun userConfiguredSiteUrl(): String =
        if (SiteNetworkPrefs.useCustomMirror(SiteType.HANIME)) {
            SiteNetworkPrefs.customMirror(SiteType.HANIME)
        } else {
            SiteNetworkPrefs.selectedMirrorUrl(SiteType.HANIME)
        }

    private fun HttpUrl.replaceAuthorityOf(configuredUrl: String): String? {
        val schemeEnd = configuredUrl.indexOf("://")
        if (schemeEnd == -1) return null
        val authorityStart = schemeEnd + 3
        val authorityEnd = configuredUrl.indexOfAny(charArrayOf('/', '?', '#'), authorityStart)
        val rest = if (authorityEnd == -1) "" else configuredUrl.substring(authorityEnd)
        val hostPart = if (host.contains(':') && !host.startsWith("[")) "[${host}]" else host
        val portPart = if (port == defaultPortOf(scheme)) "" else ":$port"
        return "$scheme://$hostPart$portPart$rest"
    }

    private fun defaultPortOf(scheme: String) = when (scheme) {
        "https" -> 443
        "http" -> 80
        else -> -1
    }

    private fun HttpUrl.origin(): String = "$scheme://$host:$port"
}
