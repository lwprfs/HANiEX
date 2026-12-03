package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirConstants
import com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirSitePreferences
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberrySitePreferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys

/**
 * Facade with the same 27 public functions as before. Reads come from the in-memory
 * [com.yenaly.han1meviewer.logic.prefs.SettingsSnapshot] through [SiteNetworkLogic] (the old rules,
 * unchanged); writes go through [SettingsStore], which updates the snapshot immediately and writes
 * SharedPreferences with `commit` as before (dual-write; the DataStore mirror follows from that).
 */
object SiteNetworkPrefs {

    private val snap get() = SettingsStore.snapshot

    private fun key(base: String, site: SiteType): String = SiteNetworkLogic.key(base, site)

    private val env = object : SiteNetworkEnv {
        override fun profile(site: SiteType): MirrorProfile {
            val profile = SiteNetworks.forSite(site)
            return object : MirrorProfile {
                override val defaultBaseUrl: String get() = profile.defaultBaseUrl
                override fun normalizeBase(raw: String): String = profile.normalizeBase(raw)
            }
        }

        override fun delegatedMirrorUrl(site: SiteType): String? = when (site) {
            SiteType.ONAIR -> OnAirSitePreferences.selectedBaseUrl
            SiteType.STRAWBERRY -> StrawberrySitePreferences.selectedBaseUrl
            else -> null
        }
    }

    fun selectedMirrorUrl(site: SiteType): String =
        SiteNetworkLogic.selectedMirrorUrl(snap, env, site)

    fun setSelectedMirrorUrl(site: SiteType, url: String) {
        if (site == SiteType.ONAIR) {
            val wanted = url.trim().trimEnd('/')
            val index = OnAirConstants.ONAIR_URL.indexOfFirst { it.trimEnd('/') == wanted }
            if (index >= 0) OnAirSitePreferences.setMirrorIndex(index)
            return
        }
        if (site == SiteType.STRAWBERRY) {
            val wanted = url.trim().trimEnd('/')
            val index = StrawberryConstants.STRAWBERRY_URL.indexOfFirst { it.trimEnd('/') == wanted }
            if (index >= 0) StrawberrySitePreferences.setMirrorIndex(index)
            return
        }
        val normalized = SiteNetworks.forSite(site).normalizeBase(url)
        SettingsStore.write(commit = true) {
            putString(SiteNetworkLogic.mirrorKey(site), normalized)
            if (site == SiteType.HANIME) {
                putString(SettingsPreferenceKeys.SELECTED_BASE_URL, normalized)
            }
        }
    }

    fun useCustomMirror(site: SiteType): Boolean = SiteNetworkLogic.useCustomMirror(snap, site)

    fun customMirror(site: SiteType): String = SiteNetworkLogic.customMirror(snap, site)

    fun appendCustomPath(site: SiteType): Boolean = SiteNetworkLogic.appendCustomPath(snap, site)

    fun setCustomMirror(site: SiteType, enabled: Boolean, url: String, appendPath: Boolean) {
        SettingsStore.write(commit = true) {
            putBoolean(key(SettingsPreferenceKeys.USE_CUSTOM_MIRROR_SITE, site), enabled)
            putString(key(SettingsPreferenceKeys.CUSTOM_MIRROR_SITE, site), url)
            putBoolean(key(SettingsPreferenceKeys.APPEND_CUSTOM_MIRROR_PATH, site), appendPath)
        }
    }

    fun customMirrorHost(site: SiteType): String? = SiteNetworkLogic.customMirrorHost(snap, site)

    fun baseUrl(site: SiteType): String = SiteNetworkLogic.baseUrl(snap, env, site)

    fun knownHosts(site: SiteType, defaults: List<String>): Array<String> =
        SiteNetworkLogic.knownHosts(snap, env, site, defaults)

    fun homeUrl(site: SiteType): String = SiteNetworkLogic.homeUrl(snap, env, site)

    fun displayUrl(site: SiteType): String = SiteNetworkLogic.displayUrl(snap, env, site)

    fun isProxyInherited(site: SiteType): Boolean = SiteNetworkLogic.isProxyInherited(snap, site)

    fun proxyType(site: SiteType): Int = SiteNetworkLogic.proxyType(snap, site)

    fun proxyIp(site: SiteType): String = SiteNetworkLogic.proxyIp(snap, site)

    fun proxyPort(site: SiteType): Int = SiteNetworkLogic.proxyPort(snap, site)

    fun setProxy(site: SiteType, type: Int, ip: String, port: Int) {
        SettingsStore.write(commit = true) {
            putInt(key(SettingsPreferenceKeys.PROXY_TYPE, site), type)
            putString(key(SettingsPreferenceKeys.PROXY_IP, site), ip)
            putInt(key(SettingsPreferenceKeys.PROXY_PORT, site), port)
        }
    }

    fun isDohInherited(site: SiteType): Boolean = SiteNetworkLogic.isDohInherited(snap, site)

    fun useDoH(site: SiteType): Boolean = SiteNetworkLogic.useDoH(snap, site)

    fun dohPreset(site: SiteType): String = SiteNetworkLogic.dohPreset(snap, site)

    fun dohCustomUrl(site: SiteType): String = SiteNetworkLogic.dohCustomUrl(snap, site)

    fun dohBootstrapIps(site: SiteType): String = SiteNetworkLogic.dohBootstrapIps(snap, site)

    fun dohTimeoutSeconds(site: SiteType): Int = SiteNetworkLogic.dohTimeoutSeconds(snap, site)

    fun setDoH(
        site: SiteType,
        enabled: Boolean,
        preset: String,
        customUrl: String,
        bootstrapIps: String,
        timeoutSeconds: Int,
    ) {
        SettingsStore.write(commit = true) {
            putBoolean(key(SettingsPreferenceKeys.USE_DOH, site), enabled)
            putString(key(SettingsPreferenceKeys.DOH_PRESET, site), preset)
            putString(key(SettingsPreferenceKeys.DOH_CUSTOM_URL, site), customUrl)
            putString(key(SettingsPreferenceKeys.DOH_BOOTSTRAP_IPS, site), bootstrapIps)
            putInt(
                key(SettingsPreferenceKeys.DOH_TIMEOUT_SECONDS, site),
                timeoutSeconds.coerceIn(1, 60)
            )
        }
    }

    fun useBuiltInHosts(site: SiteType): Boolean = SiteNetworkLogic.useBuiltInHosts(snap, site)

    fun customHostsData(site: SiteType): String = SiteNetworkLogic.customHostsData(snap, site)

    fun setUseBuiltInHosts(site: SiteType, enabled: Boolean) {
        SettingsStore.write(commit = true) {
            putBoolean(key(SettingsPreferenceKeys.USE_BUILT_IN_HOSTS, site), enabled)
        }
    }

    fun setCustomHostsData(site: SiteType, data: String) {
        SettingsStore.write(commit = true) {
            putString(key(SettingsPreferenceKeys.CUSTOM_HOSTS_DATA, site), data)
        }
    }
}
