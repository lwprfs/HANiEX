package com.yenaly.han1meviewer.sites

import android.content.Context
import androidx.navigation3.runtime.NavKey
import coil3.ImageLoader
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.di.SiteRegistryEntryPoint
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import com.yenaly.han1meviewer.logic.network.SiteNetworkProfile
import com.yenaly.han1meviewer.ui.component.SiteSwitchOption
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.ignoreErrors

/**
 * Read access to every [SiteDescriptor] contributed through Hilt multibinding.
 *
 * Shared code uses it as the fallback for sites that are not hard-coded in a `when`/list yet. It
 * never throws: if Hilt is not ready (unit tests, very early start-up) it answers "no descriptors"
 * and retries on the next call, so an early miss is not cached.
 */
object SiteRegistry {

    @Volatile private var cache: List<SiteDescriptor>? = null
    @Volatile private var profileCache: List<SiteNetworkProfile>? = null
    @Volatile private var optionCache: List<SiteSwitchOption>? = null

    fun all(): List<SiteDescriptor> {
        cache?.let { return it }
        val loaded = runCatching {
            SiteRegistryEntryPoint.get(applicationContext).siteDescriptors()
                .distinctBy { it.siteType }
                .sortedBy { it.siteType.ordinal }
        }.getOrNull() ?: return emptyList()
        cache = loaded
        return loaded
    }

    fun getOrNull(site: SiteType): SiteDescriptor? = all().firstOrNull { it.siteType == site }

    fun displayName(site: SiteType): String = getOrNull(site)?.displayName ?: site.name

    fun downloadFolder(site: SiteType): String? = getOrNull(site)?.downloadFolder ?: site.name

    fun downloadGroupName(site: SiteType): String = getOrNull(site)?.downloadGroupName ?: site.name

    fun checkInKey(site: SiteType): String? = (getOrNull(site)?.checkInKey ?: site.name.lowercase())

    /**
     * Falls back to `SiteType.name.lowercase()` (the default check-in key) when the registry is not
     * available yet, so codes like `onair:abc` still resolve in unit tests and during start-up.
     */
    fun siteForCheckInKey(key: String): SiteType? =
        all().firstOrNull { it.checkInKey == key }?.siteType
            ?: SiteType.entries.firstOrNull {
                it != SiteType.HANIME && it != SiteType.JAVCHU && it.name.lowercase() == key
            }

    fun logoRes(site: SiteType): Int? = getOrNull(site)?.logoRes

    /** Sites whose descriptor has [flag] set. */
    fun sitesWhere(flag: (SiteDescriptor) -> Boolean): List<SiteType> =
        all().filter(flag).map { it.siteType }

    /** Network profiles for [SiteNetworks]; built once so mirror lookups stay cached. */
    fun networkProfiles(): List<SiteNetworkProfile> {
        profileCache?.let { return it }
        val descriptors = all()
        if (descriptors.isEmpty()) return emptyList()
        val built = descriptors.map { d ->
            SiteNetworkProfile(
                siteType = d.siteType,
                displayName = d.displayName,
                catalogKey = d.catalogKey,
                defaultUrls = { d.defaultUrls },
                trailingSlash = d.trailingSlash,
                cloudflareFronted = d.cloudflareFronted,
            )
        }
        profileCache = built
        return built
    }

    /** Entries for the site switcher / wizard. */
    fun switchOptions(): List<SiteSwitchOption> {
        optionCache?.let { return it }
        val descriptors = all()
        if (descriptors.isEmpty()) return emptyList()
        val built = descriptors.map { d ->
            SiteSwitchOption(
                name = d.displayName,
                description = applicationContext.getString(d.descriptionRes),
                siteType = d.siteType,
                logoRes = d.logoRes,
                accentColor = d.accentColor,
            )
        }
        optionCache = built
        return built
    }

    // ---- Behaviour (phase 2 + 3) -----------------------------------------------------------
    // Every accessor answers "nothing" instead of throwing, like the data lookups above.

    fun behaviorOf(site: SiteType): SiteBehavior? = getOrNull(site)?.behavior

    fun homeRoute(site: SiteType): NavKey? = behaviorOf(site)?.homeRoute

    fun videoRoute(site: SiteType, videoCode: String, resumePosition: Long): NavKey? =
        behaviorOf(site)?.videoRoute?.invoke(videoCode, resumePosition)

    /** Like the overload above, for sites whose route needs a [path] or [autoPlay]. */
    fun videoRoute(
        site: SiteType,
        videoCode: String,
        path: String?,
        resumePosition: Long,
        autoPlay: Boolean,
    ): NavKey? = behaviorOf(site)?.let { b ->
        b.videoRouteFull?.invoke(videoCode, path, resumePosition, autoPlay)
            ?: b.videoRoute?.invoke(videoCode, resumePosition)
    }

    fun searchRoute(site: SiteType, query: String?): NavKey? =
        behaviorOf(site)?.searchRoute?.invoke(query)

    fun drawerSections(site: SiteType, scope: SiteDrawerScope): List<SiteDrawerSection> =
        behaviorOf(site)?.drawerSections?.let { runCatching { it(scope) }.getOrNull() }.orEmpty()

    fun parseDeepLink(site: SiteType, request: SiteDeepLinkRequest): SiteDeepLinkTarget? =
        behaviorOf(site)?.deepLink?.let { runCatching { it(request) }.getOrNull() }

    fun rebuildNetwork(site: SiteType) {
        behaviorOf(site)?.rebuildNetwork?.let { ignoreErrors { it() } }
    }

    /** Used by "apply network settings": rebuilds every registered site, ignoring failures. */
    fun rebuildAllNetworks() {
        all().forEach { d -> d.behavior.rebuildNetwork?.let { ignoreErrors { it() } } }
    }

    fun imageLoader(site: SiteType, context: Context): ImageLoader? =
        behaviorOf(site)?.imageLoader?.let { runCatching { it(context) }.getOrNull() }

    fun settings(site: SiteType): SiteSettingsBehavior? = behaviorOf(site)?.settings

    fun history(site: SiteType): SiteHistoryStore? = behaviorOf(site)?.history

    /** Sites that expose a [SiteHistoryStore]. */
    fun historySites(): List<SiteType> = sitesWhere { it.behavior.history != null }

    /** Live history of every registered site; never completes empty, so it is safe to `combine`. */
    fun observeHistories(): Flow<List<Pair<SiteType, SiteHistoryRow>>> {
        val sources = all().mapNotNull { d ->
            d.behavior.history?.let { store ->
                store.observe()
                    .catch { emit(emptyList()) }
                    .map { rows -> rows.map { d.siteType to it } }
            }
        }
        if (sources.isEmpty()) return flowOf(emptyList())
        return combine(sources) { parts -> parts.toList().flatten() }
    }

    /** Backup payloads keyed by check-in key; sites whose export fails are skipped. */
    suspend fun exportSiteHistories(): Map<String, String> = buildMap {
        all().forEach { d ->
            val store = d.behavior.history ?: return@forEach
            runCatching { store.exportJson() }.getOrNull()?.let { put(d.checkInKey, it) }
        }
    }

    suspend fun importSiteHistory(checkInKey: String, json: String) {
        val site = siteForCheckInKey(checkInKey) ?: return
        history(site)?.importJson(json)
    }

    fun downloadClient(site: SiteType): OkHttpClient? =
        behaviorOf(site)?.downloads?.client?.let { runCatching { it() }.getOrNull() }

    fun downloadHeaders(site: SiteType, rawCode: String): Map<String, String> =
        behaviorOf(site)?.downloads?.headers
            ?.let { runCatching { it(rawCode) }.getOrNull() }
            .orEmpty()

    /** `null` when the site has no resolver or no playable stream; the caller reports it. */
    suspend fun resolveStream(site: SiteType, rawCode: String): SiteStream? =
        behaviorOf(site)?.downloads?.resolveStream?.invoke(rawCode)
}
