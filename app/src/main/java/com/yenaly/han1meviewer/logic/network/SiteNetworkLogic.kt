package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.prefs.SettingsKeys
import com.yenaly.han1meviewer.logic.prefs.SettingsKeys.LAST_HANIME_DOMAIN
import com.yenaly.han1meviewer.logic.prefs.SettingsSnapshot
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The two things of a site profile that the mirror logic needs (`SiteNetworkProfile` provides both). */
internal interface MirrorProfile {
    val defaultBaseUrl: String
    fun normalizeBase(raw: String): String
}

/** Everything the per-site network rules need from outside the settings snapshot. */
internal interface SiteNetworkEnv {
    fun profile(site: SiteType): MirrorProfile

    /**
     * OnAir and Strawberry keep their mirror in their own preferences (a mirror index, not a URL
     * key). Returns that URL for those two sites and null for every other site.
     */
    fun delegatedMirrorUrl(site: SiteType): String?
}

/**
 * The per-site network rules of `SiteNetworkPrefs`, moved here unchanged and reading a
 * [SettingsSnapshot] instead of SharedPreferences. Key naming: bare key for Hanime1,
 * `<key>__<site lowercased>` for every other site.
 *
 * Inheritance is key presence, as before: a site owns proxy / DoH only if its own
 * `proxy_type__<site>` / `use_doh__<site>` key exists (else it reads Hanime1's); Javchu reads
 * Hanime1's hosts until `use_built_in_hosts__javchu` exists; every other site owns its hosts.
 */
internal object SiteNetworkLogic {

    fun key(base: String, site: SiteType): String = SettingsKeys.siteKey(base, site)

    fun mirrorKey(site: SiteType): String = when (site) {
        SiteType.HANIME -> SettingsPreferenceKeys.DOMAIN_NAME
        SiteType.MISSAV -> SettingsKeys.MISSAV_BASE_URL
        SiteType.HENTAIMAMA -> SettingsKeys.HENTAIMAMA_BASE_URL
        SiteType.JAVCHU -> SettingsKeys.JAVCHU_BASE_URL
        else -> SettingsKeys.SITE_BASE_URL + SettingsKeys.SEP + site.name.lowercase()
    }

    fun selectedMirrorUrl(s: SettingsSnapshot, env: SiteNetworkEnv, site: SiteType): String {
        env.delegatedMirrorUrl(site)?.let { return it }
        val profile = env.profile(site)
        var raw = s.getString(mirrorKey(site), null)
        if (site == SiteType.HANIME && raw != null &&
            raw.toHttpUrlOrNull()?.host.equals("javchu.com", ignoreCase = true)
        ) {
            raw = s.getString(LAST_HANIME_DOMAIN, null)
        }
        return if (raw.isNullOrBlank()) profile.defaultBaseUrl else profile.normalizeBase(raw)
    }

    fun useCustomMirror(s: SettingsSnapshot, site: SiteType): Boolean =
        s.getBoolean(key(SettingsPreferenceKeys.USE_CUSTOM_MIRROR_SITE, site), false)

    fun customMirror(s: SettingsSnapshot, site: SiteType): String =
        s.getString(key(SettingsPreferenceKeys.CUSTOM_MIRROR_SITE, site), "").orEmpty()

    fun appendCustomPath(s: SettingsSnapshot, site: SiteType): Boolean =
        s.getBoolean(key(SettingsPreferenceKeys.APPEND_CUSTOM_MIRROR_PATH, site), true)

    fun customMirrorHost(s: SettingsSnapshot, site: SiteType): String? {
        if (!useCustomMirror(s, site)) return null
        return customMirror(s, site).trim().toHttpUrlOrNull()?.host
    }

    private fun rootOf(url: String): String {
        val parsed = url.toHttpUrlOrNull() ?: return url
        return parsed.newBuilder().encodedPath("/").query(null).fragment(null).build().toString()
    }

    fun baseUrl(s: SettingsSnapshot, env: SiteNetworkEnv, site: SiteType): String {
        val custom = customMirror(s, site).trim()
        if (useCustomMirror(s, site) && custom.isNotBlank()) {
            val url = if (appendCustomPath(s, site)) custom else rootOf(custom)
            return env.profile(site).normalizeBase(url)
        }
        return selectedMirrorUrl(s, env, site)
    }

    fun knownHosts(
        s: SettingsSnapshot,
        env: SiteNetworkEnv,
        site: SiteType,
        defaults: List<String>,
    ): Array<String> {
        val current = baseUrl(s, env, site).toHttpUrlOrNull()?.host
        return (defaults + listOfNotNull(current)).distinct().toTypedArray()
    }

    fun homeUrl(s: SettingsSnapshot, env: SiteNetworkEnv, site: SiteType): String {
        val custom = customMirror(s, site).trim()
        if (useCustomMirror(s, site) && custom.isNotBlank()) return custom
        val base = baseUrl(s, env, site)
        return if (site == SiteType.JAVCHU) base.trimEnd('/') else base
    }

    fun displayUrl(s: SettingsSnapshot, env: SiteNetworkEnv, site: SiteType): String {
        val custom = customMirror(s, site).trim()
        if (useCustomMirror(s, site) && custom.isNotBlank()) return "$custom (Custom)"
        return baseUrl(s, env, site)
    }

    // ---- proxy: owned iff the site's own proxy_type key exists ----

    private fun proxyOwned(s: SettingsSnapshot, site: SiteType): Boolean =
        site == SiteType.HANIME || key(SettingsPreferenceKeys.PROXY_TYPE, site) in s

    private fun proxySite(s: SettingsSnapshot, site: SiteType): SiteType =
        if (proxyOwned(s, site)) site else SiteType.HANIME

    fun isProxyInherited(s: SettingsSnapshot, site: SiteType): Boolean = !proxyOwned(s, site)

    fun proxyType(s: SettingsSnapshot, site: SiteType): Int =
        s.getInt(
            key(SettingsPreferenceKeys.PROXY_TYPE, proxySite(s, site)),
            HProxySelector.TYPE_SYSTEM
        )

    fun proxyIp(s: SettingsSnapshot, site: SiteType): String =
        s.getString(key(SettingsPreferenceKeys.PROXY_IP, proxySite(s, site)), "").orEmpty()

    fun proxyPort(s: SettingsSnapshot, site: SiteType): Int =
        s.getInt(key(SettingsPreferenceKeys.PROXY_PORT, proxySite(s, site)), -1)

    // ---- DoH: owned iff the site's own use_doh key exists ----

    private fun dohOwned(s: SettingsSnapshot, site: SiteType): Boolean =
        site == SiteType.HANIME || key(SettingsPreferenceKeys.USE_DOH, site) in s

    private fun dohSite(s: SettingsSnapshot, site: SiteType): SiteType =
        if (dohOwned(s, site)) site else SiteType.HANIME

    fun isDohInherited(s: SettingsSnapshot, site: SiteType): Boolean = !dohOwned(s, site)

    fun useDoH(s: SettingsSnapshot, site: SiteType): Boolean =
        s.getBoolean(key(SettingsPreferenceKeys.USE_DOH, dohSite(s, site)), false)

    fun dohPreset(s: SettingsSnapshot, site: SiteType): String =
        s.getString(key(SettingsPreferenceKeys.DOH_PRESET, dohSite(s, site)), "alidns") ?: "alidns"

    fun dohCustomUrl(s: SettingsSnapshot, site: SiteType): String =
        s.getString(key(SettingsPreferenceKeys.DOH_CUSTOM_URL, dohSite(s, site)), "").orEmpty()

    fun dohBootstrapIps(s: SettingsSnapshot, site: SiteType): String =
        s.getString(key(SettingsPreferenceKeys.DOH_BOOTSTRAP_IPS, dohSite(s, site)), "").orEmpty()

    fun dohTimeoutSeconds(s: SettingsSnapshot, site: SiteType): Int =
        s.getInt(key(SettingsPreferenceKeys.DOH_TIMEOUT_SECONDS, dohSite(s, site)), 10)

    // ---- hosts: Javchu inherits Hanime1 until its own key exists ----

    private fun hostsSite(s: SettingsSnapshot, site: SiteType): SiteType =
        if (site == SiteType.JAVCHU &&
            key(SettingsPreferenceKeys.USE_BUILT_IN_HOSTS, site) !in s
        ) SiteType.HANIME else site

    fun useBuiltInHosts(s: SettingsSnapshot, site: SiteType): Boolean =
        s.getBoolean(key(SettingsPreferenceKeys.USE_BUILT_IN_HOSTS, hostsSite(s, site)), false)

    fun customHostsData(s: SettingsSnapshot, site: SiteType): String =
        s.getString(key(SettingsPreferenceKeys.CUSTOM_HOSTS_DATA, hostsSite(s, site)), "").orEmpty()
}
