package com.yenaly.han1meviewer.logic.prefs

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys

/**
 * Which legacy SharedPreferences keys the [SettingsSnapshot] holds (see [isManaged]: all
 * non-sensitive keys since Phase 2 steps 2-6).
 *
 * Phase 2, sub-step 1 (still available as [isManagedInSubStep1]): per-site network keys (`<base>` for Hanime1, `<base>__<site lowercased>`
 * for every other site, plus the special mirror keys) and the exact keys of the 16 low-risk sites'
 * `*Settings.kt` files. Cookie / auth / token keys are never managed
 * ([LegacyKeyMapper.isSensitiveKey]); they stay in SharedPreferences only.
 */
object SettingsKeys {

    const val SEP = "__"
    const val LAST_HANIME_DOMAIN = "last_hanime_domain"
    const val MISSAV_BASE_URL = "missav_base_url"
    const val HENTAIMAMA_BASE_URL = "hentaimama_base_url"
    const val JAVCHU_BASE_URL = "javchu_base_url"
    const val SITE_BASE_URL = "site_base_url"

    /** Bases that SiteNetworkPrefs suffixes with `__<site>` (Hanime1: bare). */
    private val SUFFIXED_BASES: Set<String> = setOf(
        SettingsPreferenceKeys.USE_CUSTOM_MIRROR_SITE,
        SettingsPreferenceKeys.CUSTOM_MIRROR_SITE,
        SettingsPreferenceKeys.APPEND_CUSTOM_MIRROR_PATH,
        SettingsPreferenceKeys.PROXY_TYPE,
        SettingsPreferenceKeys.PROXY_IP,
        SettingsPreferenceKeys.PROXY_PORT,
        SettingsPreferenceKeys.USE_DOH,
        SettingsPreferenceKeys.DOH_PRESET,
        SettingsPreferenceKeys.DOH_CUSTOM_URL,
        SettingsPreferenceKeys.DOH_BOOTSTRAP_IPS,
        SettingsPreferenceKeys.DOH_TIMEOUT_SECONDS,
        SettingsPreferenceKeys.USE_BUILT_IN_HOSTS,
        SettingsPreferenceKeys.CUSTOM_HOSTS_DATA,
        SITE_BASE_URL,
    )

    /** Exact keys without a site suffix. */
    private val BARE_KEYS: Set<String> = setOf(
        SettingsPreferenceKeys.DOMAIN_NAME,
        SettingsPreferenceKeys.SELECTED_BASE_URL,
        LAST_HANIME_DOMAIN,
        MISSAV_BASE_URL,
        HENTAIMAMA_BASE_URL,
        JAVCHU_BASE_URL,
    )

    /**
     * Exact keys of the 16 sites' settings (Buondua and Blinkgirl have none) plus the shared
     * `show_played_indicator` that four of them read through `Preferences.showPlayedIndicator`.
     * Spelled out on purpose: a prefix rule would also catch `wumaobi_*` / `leakgallery_*` /
     * `redgifs_*` auth keys.
     */
    val SITE_SETTING_KEYS: Set<String> = setOf(
        "coomer_photo_columns", "coomer_viewer_tap_next",
        "coser_photo_columns", "coser_pref_quality", "coser_viewer_tap_next",
        "cosplayboobs_photo_columns", "cosplayboobs_pref_quality", "cosplayboobs_viewer_tap_next",
        "cosplaytele_photo_columns", "cosplaytele_pref_quality", "cosplaytele_viewer_tap_next",
        "fuckingsession_section_order", "fuckingsession_sections_hidden",
        "fullvideos_pref_quality", "fullvideos_section_order", "fullvideos_sections_hidden",
        "hornysimp_section_order", "hornysimp_sections_hidden",
        "leakgallery_default_section", "leakgallery_photo_columns", "leakgallery_viewer_tap_next",
        "redgifs_quality", "redgifs_verified_only",
        "strawberryfields_photo_columns", "strawberryfields_viewer_tap_next",
        "supjav_auto_fallback", "supjav_language", "supjav_pref_quality", "supjav_server_order",
        "supjav_servers_disabled", "supjav_subtitle_source", "supjav_subtitlecat_language",
        "supjav_subtitlecat_translate",
        "thotvid_section_order", "thotvid_sections_hidden",
        "wumaobi_pref_quality", "wumaobi_section_order", "wumaobi_sections_hidden",
        "xxxtube_section_order", "xxxtube_sections_hidden",
        SettingsPreferenceKeys.SHOW_PLAYED_INDICATOR,
    )

    private val SITE_SUFFIXES: Set<String> =
        SiteType.entries.mapTo(HashSet()) { it.name.lowercase() }

    /** `base` for Hanime1, `base__<site>` otherwise (same rule as SiteNetworkPrefs.key). */
    fun siteKey(base: String, site: SiteType): String =
        if (site == SiteType.HANIME) base else base + SEP + site.name.lowercase()

    /**
     * Phase 2 steps 2-6 / Phase 3: the snapshot holds **every** key of the default SharedPreferences
     * file except cookie / auth / token / login keys ([LegacyKeyMapper.isSensitiveKey]). That is the
     * same set the DataStore mirror already copies, so snapshot, mirror and the legacy file agree on
     * what is "settings". Sensitive keys keep being served straight from SharedPreferences by
     * [SnapshotSharedPreferences].
     */
    fun isManaged(key: String): Boolean = !LegacyKeyMapper.isSensitiveKey(key)

    /**
     * The narrower rule of Phase 2 sub-step 1 (per-site network keys, mirror keys, the 16 sites'
     * settings). Kept only so tests can prove the wider rule is a strict superset of it.
     */
    fun isManagedInSubStep1(key: String): Boolean {
        if (LegacyKeyMapper.isSensitiveKey(key)) return false
        if (key in BARE_KEYS || key in SITE_SETTING_KEYS || key in SUFFIXED_BASES) return true
        val at = key.indexOf(SEP)
        if (at <= 0) return false
        return key.substring(0, at) in SUFFIXED_BASES && key.substring(at + SEP.length) in SITE_SUFFIXES
    }
}
