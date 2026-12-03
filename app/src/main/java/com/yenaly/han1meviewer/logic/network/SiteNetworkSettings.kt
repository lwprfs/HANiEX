package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.prefs.SettingsSnapshot
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys as K

/**
 * Docs/MIGRATION_PLAN.md section 4: the explicit, testable form of the per-site inheritance rule.
 *
 * A group that is `null` means "inherit from Hanime1" (Javchu for hosts). Today that is encoded by
 * key presence (`proxy_type__<site>` exists or not); [SiteNetworkSettingsMapper] translates between
 * the two in both directions. Hanime1 itself always owns all three groups.
 *
 * Purely additive: `SiteNetworkPrefs` / `SiteNetworkLogic` still answer every read, so nothing in the
 * app changes behaviour. The mapper's tests prove the model and the key-presence rules agree.
 */
internal data class ProxyGroup(val type: Int, val ip: String, val port: Int)

internal data class DohGroup(
    val enabled: Boolean,
    val preset: String,
    val customUrl: String,
    val bootstrapIps: String,
    val timeoutSeconds: Int,
)

internal data class HostsGroup(val useBuiltIn: Boolean, val customHostsData: String)

internal data class SiteNetworkSettings(
    val site: SiteType,
    /** Raw stored mirror value (null = key absent, the profile default applies). */
    val selectedMirrorRaw: String?,
    val useCustomMirror: Boolean,
    val customMirror: String,
    val appendCustomPath: Boolean,
    val proxy: ProxyGroup?,
    val doh: DohGroup?,
    val hosts: HostsGroup?,
)

internal object SiteNetworkSettingsMapper {

    private fun key(base: String, site: SiteType) = SiteNetworkLogic.key(base, site)

    private val PROXY_BASES = listOf(K.PROXY_TYPE, K.PROXY_IP, K.PROXY_PORT)
    private val DOH_BASES = listOf(
        K.USE_DOH, K.DOH_PRESET, K.DOH_CUSTOM_URL, K.DOH_BOOTSTRAP_IPS, K.DOH_TIMEOUT_SECONDS,
    )
    private val HOSTS_BASES = listOf(K.USE_BUILT_IN_HOSTS, K.CUSTOM_HOSTS_DATA)

    /** Only Javchu may have inherited hosts; every other site owns them (defaults when unset). */
    private fun hostsInherited(s: SettingsSnapshot, site: SiteType): Boolean =
        site == SiteType.JAVCHU && key(K.USE_BUILT_IN_HOSTS, site) !in s

    fun read(s: SettingsSnapshot, site: SiteType): SiteNetworkSettings = SiteNetworkSettings(
        site = site,
        selectedMirrorRaw = s.getString(SiteNetworkLogic.mirrorKey(site), null),
        useCustomMirror = SiteNetworkLogic.useCustomMirror(s, site),
        customMirror = SiteNetworkLogic.customMirror(s, site),
        appendCustomPath = SiteNetworkLogic.appendCustomPath(s, site),
        proxy = if (SiteNetworkLogic.isProxyInherited(s, site)) null else ProxyGroup(
            SiteNetworkLogic.proxyType(s, site),
            SiteNetworkLogic.proxyIp(s, site),
            SiteNetworkLogic.proxyPort(s, site),
        ),
        doh = if (SiteNetworkLogic.isDohInherited(s, site)) null else DohGroup(
            SiteNetworkLogic.useDoH(s, site),
            SiteNetworkLogic.dohPreset(s, site),
            SiteNetworkLogic.dohCustomUrl(s, site),
            SiteNetworkLogic.dohBootstrapIps(s, site),
            SiteNetworkLogic.dohTimeoutSeconds(s, site),
        ),
        hosts = if (hostsInherited(s, site)) null else HostsGroup(
            SiteNetworkLogic.useBuiltInHosts(s, site),
            SiteNetworkLogic.customHostsData(s, site),
        ),
    )

    /**
     * Legacy-key changes that make a snapshot read back as [settings] (null value = remove the key).
     * A null group removes all of its keys, which is exactly "inherit" under the key-presence rule.
     */
    fun toChanges(settings: SiteNetworkSettings): Map<String, Any?> {
        val site = settings.site
        if (site == SiteType.HANIME) {
            require(settings.proxy != null && settings.doh != null && settings.hosts != null) {
                "Hanime1 owns proxy, DoH and hosts; null (inherit) is not allowed"
            }
        } else {
            require(site == SiteType.JAVCHU || settings.hosts != null) {
                "only Javchu may inherit hosts"
            }
        }
        val out = LinkedHashMap<String, Any?>()
        out[SiteNetworkLogic.mirrorKey(site)] = settings.selectedMirrorRaw
        if (site == SiteType.HANIME) out[K.SELECTED_BASE_URL] = settings.selectedMirrorRaw
        out[key(K.USE_CUSTOM_MIRROR_SITE, site)] = settings.useCustomMirror
        out[key(K.CUSTOM_MIRROR_SITE, site)] = settings.customMirror
        out[key(K.APPEND_CUSTOM_MIRROR_PATH, site)] = settings.appendCustomPath

        val proxy = settings.proxy
        out[key(K.PROXY_TYPE, site)] = proxy?.type
        out[key(K.PROXY_IP, site)] = proxy?.ip
        out[key(K.PROXY_PORT, site)] = proxy?.port

        val doh = settings.doh
        out[key(K.USE_DOH, site)] = doh?.enabled
        out[key(K.DOH_PRESET, site)] = doh?.preset
        out[key(K.DOH_CUSTOM_URL, site)] = doh?.customUrl
        out[key(K.DOH_BOOTSTRAP_IPS, site)] = doh?.bootstrapIps
        out[key(K.DOH_TIMEOUT_SECONDS, site)] = doh?.timeoutSeconds

        val hosts = settings.hosts
        out[key(K.USE_BUILT_IN_HOSTS, site)] = hosts?.useBuiltIn
        out[key(K.CUSTOM_HOSTS_DATA, site)] = hosts?.customHostsData
        return out
    }

    /** The effective group a site really uses: its own, else Hanime1's. */
    fun effectiveProxy(site: SiteNetworkSettings, hanime: SiteNetworkSettings): ProxyGroup =
        site.proxy ?: checkNotNull(hanime.proxy)

    fun effectiveDoh(site: SiteNetworkSettings, hanime: SiteNetworkSettings): DohGroup =
        site.doh ?: checkNotNull(hanime.doh)

    fun effectiveHosts(site: SiteNetworkSettings, hanime: SiteNetworkSettings): HostsGroup =
        site.hosts ?: checkNotNull(hanime.hosts)

    /** For tests: every key base a group owns. */
    internal val groupBases: Map<String, List<String>> =
        mapOf("proxy" to PROXY_BASES, "doh" to DOH_BASES, "hosts" to HOSTS_BASES)
}
