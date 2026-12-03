# HANiEX: Hilt + DataStore migration plan (Task 4)

> Status: Phases 0-4 are implemented (all UNBUILT: no SDK in the authoring sandbox). See `PHASE0_REPORT.md`, `PHASE1_REPORT.md`, `PHASE2_STEP1_REPORT.md` and `PHASE2_PHASE3_PHASE4_REPORT.md`. The one deliberately deferred item is Phase 4's "stop dual-writing to SharedPreferences" (plan: two shipped releases after Phase 1).

Upstream reference: `../Han1meViewer` (`logic/prefs/AppDataStore.kt`, `AppSettings.kt`, `LegacySettingsMigration.kt`, `logic/session/*`, `di/AppModule.kt`, `ui/viewmodel/PagedListLoader.kt`, `UiEffect.kt`). Target versions from upstream `libs.versions.toml`: hilt 2.60.1, androidx-hilt 1.4.0, datastore 1.1.7. HANiEX already uses KSP 2.3.11, so the Hilt compilers run through KSP (no kapt). HANiEX currently has **no** Hilt or DataStore dependency.

How the numbers below were produced: static text search over `app/src/main/java` (no build was possible in the authoring environment). "Call sites" = textual occurrences of `Preferences.<member>` / `SiteNetworkPrefs.<fn>` / raw SharedPreferences handles. They are good for sizing, not exact semantic counts (e.g. a member referenced through `with(Preferences)` is missed).

## 1. Inventory

### 1.1 Storage today

- One default SharedPreferences file (`PreferenceManager.getDefaultSharedPreferences`), exposed as `Preferences.preferenceSp`, plus a second legacy helper pair `getSpValue/putSpValue` (file named after the package; `util/Preferences.kt`) used for a few login/clipboard/update keys.
- `object Preferences` (`Preferences.kt`, 596 lines) has **123 members**, backed by **86 distinct literal SP keys**; the rest are derived values or in-memory `MutableStateFlow`s.
- `SiteNetworkPrefs` (`logic/network/SiteNetworkPrefs.kt`) stores per-site network settings in the **same** SP file by suffixing keys: Hanime1 uses the bare key, every other site uses `<key>__<site name lowercased>`.
- Site-private stores that bypass `Preferences` (cookie jars, auth stores, `*SitePreferences`, search-history repos) also read/write the same SP file or their own files. They are listed per module in 1.4.

### 1.2 `Preferences.*` members

`Total` = call sites outside `Preferences.kt`; `Core` = outside `SitesHub/`; `Site modules` = call sites inside `SitesHub/<Site>/`.

| Member | SP key(s) | Total | Core | Site modules |
|---|---|---:|---:|---|
| `preferenceSp` | _(derived / in-memory)_ | 241 | 120 | HentaiMama 36, MissAV 21, OnAir 12, Strawberry 12, FapFolder 8, XHamster 6, Hanime1 5, RouVideo 4, Wumaobi 4, Coomer 1, Coser 1, Cosplayboobs 1, Cosplaytele 1, FuckingSession 1, FullVideos 1, HornySimp 1, LeakGallery 1, RedGifs 1, StrawberryFields 1, SupJav 1, Thotvid 1, XXXTube 1 |
| `isAlreadyLogin` | `ALREADY_LOGIN` | 14 | 1 | Hanime1 13 |
| `loginStateFlow` | _(derived / in-memory)_ | 2 | 2 | — |
| `usageNoticeAccepted` | `usage_notice_accepted` | 2 | 2 | — |
| `lastHandledClipboard` | `last_handled_clipboard` | 2 | 2 | — |
| `savedUserId` | `SAVED_USER_ID` | 11 | 0 | Hanime1 11 |
| `loginCookie` | `LOGIN_COOKIE` | 1 | 1 | — |
| `loginCookieStateFlow` | _(derived / in-memory)_ | 2 | 0 | Hanime1 2 |
| `cloudFlareCookie` | `CLOUDFLARE_COOKIE` | 1 | 1 | — |
| `cloudFlareCookieStateFlow` | _(derived / in-memory)_ | 1 | 0 | Hanime1 1 |
| `updateNodeId` | `update_node_id` | 4 | 4 | — |
| `lastUpdatePopupTime` | `last_update_popup_time` | 2 | 2 | — |
| `updatePopupIntervalDays` | `update_popup_interval_days` | 2 | 2 | — |
| `updateInstaller` | `update_installer` | 5 | 5 | — |
| `useCIUpdateChannel` | `use_ci_update_channel` | 4 | 4 | — |
| `isUpdateDialogVisible` | _(derived / in-memory)_ | 2 | 2 | — |
| `siteType` | `site_type` | 34 | 34 | — |
| `disabledSites` | `disabled_sites` | 5 | 5 | — |
| `pinnedSites` | `pinned_sites` | 3 | 3 | — |
| `missAvBaseUrl` | _(derived / in-memory)_ | 15 | 1 | MissAV 14 |
| `missAvLockQuality` | `missav_lock_quality` | 4 | 0 | MissAV 4 |
| `missAvSubtitleSource` | `missav_subtitle_source` | 3 | 0 | MissAV 3 |
| `missAvSubtitleCatLanguage` | `missav_subtitlecat_language` | 4 | 0 | MissAV 4 |
| `missAvSubtitleCatTranslate` | `missav_subtitlecat_translate` | 4 | 0 | MissAV 4 |
| `missAvPreferredQuality` | `missav_preferred_quality` | 5 | 1 | MissAV 4 |
| `hentaiMamaBaseUrl` | _(derived / in-memory)_ | 1 | 0 | HentaiMama 1 |
| `fapFolderBaseUrl` | _(derived / in-memory)_ | 1 | 0 | FapFolder 1 |
| `supJavBaseUrl` | _(derived / in-memory)_ | 1 | 0 | SupJav 1 |
| `rouVideoBaseUrl` | _(derived / in-memory)_ | 1 | 0 | RouVideo 1 |
| `xHamsterBaseUrl` | _(derived / in-memory)_ | 1 | 0 | XHamster 1 |
| `buonduaBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Buondua 1 |
| `blinkgirlBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Blinkgirl 1 |
| `cosplayteleBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Cosplaytele 1 |
| `cosplayboobsBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Cosplayboobs 1 |
| `strawberryFieldsBaseUrl` | _(derived / in-memory)_ | 1 | 0 | StrawberryFields 1 |
| `coserBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Coser 1 |
| `coomerBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Coomer 1 |
| `leakgalleryBaseUrl` | _(derived / in-memory)_ | 1 | 0 | LeakGallery 1 |
| `fullVideosBaseUrl` | _(derived / in-memory)_ | 1 | 0 | FullVideos 1 |
| `wumaobiBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Wumaobi 1 |
| `fuckingSessionBaseUrl` | _(derived / in-memory)_ | 1 | 0 | FuckingSession 1 |
| `hornySimpBaseUrl` | _(derived / in-memory)_ | 1 | 0 | HornySimp 1 |
| `redGifsBaseUrl` | _(derived / in-memory)_ | 1 | 0 | RedGifs 1 |
| `xxxTubeBaseUrl` | _(derived / in-memory)_ | 1 | 0 | XXXTube 1 |
| `thotvidBaseUrl` | _(derived / in-memory)_ | 1 | 0 | Thotvid 1 |
| `javchuBaseUrl` | _(derived / in-memory)_ | 0 | 0 | — |
| `onAirBaseUrl` | _(derived / in-memory)_ | 2 | 0 | OnAir 2 |
| `strawberryBaseUrl` | _(derived / in-memory)_ | 3 | 0 | Strawberry 3 |
| `allowPipMode` | `allow_pip_mode` | 5 | 3 | Hanime1 2 |
| `pinVideoToTop` | `pin_video_to_top` | 3 | 2 | Hanime1 1 |
| `pinchZoomFullscreen` | `pinch_zoom_fullscreen` | 3 | 3 | — |
| `swipeUpFullscreen` | `swipe_up_fullscreen` | 3 | 3 | — |
| `switchPlayerKernel` | `switch_player_kernel` | 2 | 1 | Hanime1 1 |
| `showBottomProgress` | `show_bottom_progress` | 3 | 3 | — |
| `playerSpeed` | `player_speed` | 3 | 3 | — |
| `slideSensitivity` | `slide_sensitivity` | 4 | 4 | — |
| `longPressSpeedTime` | `long_press_speed_times` | 3 | 3 | — |
| `videoLanguage` | `video_language` | 5 | 5 | — |
| `videoQuality` | `default_video_quality` | 3 | 3 | — |
| `showPlayedIndicator` | `show_played_indicator` | 8 | 1 | FuckingSession 1, Hanime1 1, HornySimp 1, OnAir 1, Strawberry 1, Thotvid 1, XXXTube 1 |
| `watchedProgressThreshold` | `watched_progress_threshold` | 3 | 2 | Hanime1 1 |
| `autoPlayNext` | `auto_play_next` | 2 | 0 | Hanime1 2 |
| `relatedVideoAsTab` | `related_video_as_tab` | 3 | 1 | Hanime1 2 |
| `searchPagination` | `search_pagination` | 12 | 1 | Hanime1 11 |
| `searchGridColumnsConfig` | `search_grid_columns_compact`, `search_grid_columns_expanded`, `search_grid_columns_large`, `search_grid_columns_medium` | 2 | 2 | — |
| `videoGridColumnsConfig` | `video_grid_columns_compact`, `video_grid_columns_expanded`, `video_grid_columns_large`, `video_grid_columns_medium` | 2 | 2 | — |
| `horizontalCardCountConfig` | `horizontal_card_count_compact`, `horizontal_card_count_expanded`, `horizontal_card_count_medium`, `horizontal_card_count_narrow` | 3 | 2 | HentaiMama 1 |
| `fakeLauncherIcon` | `pref_fake_launcher_icon` | 2 | 2 | — |
| `isAvSite` | _(derived / in-memory)_ | 5 | 1 | Hanime1 4 |
| `baseUrl` | _(derived / in-memory)_ | 19 | 7 | Hanime1 12 |
| `homeUrl` | _(derived / in-memory)_ | 1 | 0 | Hanime1 1 |
| `useCustomMirrorSite` | _(derived / in-memory)_ | 1 | 1 | — |
| `customMirrorSite` | _(derived / in-memory)_ | 0 | 0 | — |
| `appendCustomMirrorPath` | _(derived / in-memory)_ | 0 | 0 | — |
| `displayUrl` | _(derived / in-memory)_ | 3 | 3 | — |
| `selectedBaseUrl` | `selectedBaseUrl` | 0 | 0 | — |
| `useBuiltInHosts` | _(derived / in-memory)_ | 1 | 1 | — |
| `useBackupMediaCdn` | `use_backup_media_cdn` | 4 | 4 | — |
| `customHostsData` | _(derived / in-memory)_ | 0 | 0 | — |
| `useDoH` | _(derived / in-memory)_ | 1 | 1 | — |
| `dohPreset` | _(derived / in-memory)_ | 1 | 1 | — |
| `dohCustomUrl` | _(derived / in-memory)_ | 0 | 0 | — |
| `dohBootstrapIps` | _(derived / in-memory)_ | 0 | 0 | — |
| `dohTimeoutSeconds` | _(derived / in-memory)_ | 0 | 0 | — |
| `whenCountdownRemind` | `when_countdown_remind` | 3 | 3 | — |
| `showCommentWhenCountdown` | `show_comment_when_countdown` | 2 | 2 | — |
| `hKeyframesEnable` | `h_keyframes_enable` | 3 | 3 | — |
| `sharedHKeyframesEnable` | `shared_h_keyframes_enable` | 2 | 2 | — |
| `sharedHKeyframesUseFirst` | `shared_h_keyframes_use_first` | 2 | 2 | — |
| `proxyType` | _(derived / in-memory)_ | 3 | 3 | — |
| `proxyIp` | _(derived / in-memory)_ | 2 | 2 | — |
| `proxyPort` | _(derived / in-memory)_ | 2 | 2 | — |
| `isAnalyticsEnabled` | `use_analytics` | 2 | 2 | — |
| `downloadCountLimit` | `download_count_limit` | 6 | 6 | — |
| `collapseDownloadedGroup` | `collapse_downloaded_group` | 3 | 2 | Hanime1 1 |
| `downloadAutoGroup` | `download_auto_group` | 6 | 4 | Hanime1 2 |
| `downloadGroupNameFromSeriesName` | `download_group_name_from_series_name` | 2 | 0 | Hanime1 2 |
| `downloadGroupNameTraditional` | `download_group_traditional` | 2 | 0 | Hanime1 2 |
| `isUsePrivateStorage` | `use_private_storage` | 14 | 13 | Hanime1 1 |
| `safDownloadPath` | `KEY_TREE_URI` | 13 | 12 | Hanime1 1 |
| `useDarkMode` | `use_dark_mode` | 6 | 6 | — |
| `themeColor` | `theme_color` | 2 | 2 | — |
| `pureBlackDarkMode` | `pure_black_dark_mode` | 2 | 2 | — |
| `allowResumePlayback` | `allow_resume_playback` | 4 | 4 | — |
| `searchArtistIgnoreVideoType` | `search_artist_ignore_video_type` | 2 | 1 | Hanime1 1 |
| `disableMobileDataWarning` | `disable_mobile_data_warning` | 2 | 2 | — |
| `hideAppPreview` | `hide_app_preview` | 2 | 2 | — |
| `downloadWifiOnly` | `download_wifi_only` | 4 | 4 | — |
| `appFontScale` | `app_font_scale` | 3 | 3 | — |
| `ignoreSystemDisplaySize` | `ignore_system_display_size` | 2 | 2 | — |
| `showExitConfirm` | `show_exit_confirm` | 2 | 1 | Hanime1 1 |
| `mpvProfile` | `mpv_profile` | 3 | 3 | — |
| `enableGPUNextRenderer` | `mpv_gpu_next_render` | 3 | 3 | — |
| `mpvInterpolation` | `mpv_interpolation` | 2 | 2 | — |
| `mpvDeband` | `mpv_deband` | 2 | 2 | — |
| `mpvFramedrop` | `mpv_framedrop` | 3 | 3 | — |
| `mpvHwdec` | `mpv_hwdecx` | 3 | 3 | — |
| `mpvCacheSecs` | `mpv_cache_secs` | 4 | 4 | — |
| `mpvTlsVerify` | `mpv_tls_verify` | 3 | 3 | — |
| `mpvNetworkTimeout` | `mpv_network_timeout` | 5 | 5 | — |
| `customMpvParams` | `mpv_custom_parameters` | 2 | 2 | — |
| `downloadSpeedLimit` | `download_speed_limit` | 1 | 1 | — |
| `missAvUuid` | `missav_uuid` | 1 | 0 | MissAV 1 |

Notes: `preferenceSp` itself is the raw handle (the 241 uses are direct SP access that must be migrated separately, see 1.4). Keys named `*_base_url`, `site_base_url__*` and the per-site settings live partly in `SettingsPreferenceKeys` (`ui/navigation/settings/SettingsPreferenceKeys.kt`).

### 1.3 `SiteNetworkPrefs` keys

Key = base name, with `__<site>` appended for every site except Hanime1. Mirror keys are special: Hanime1 `domain_name` (also mirrored into `selectedBaseUrl`), MissAV `missav_base_url`, HentaiMama `hentaimama_base_url`, Javchu `javchu_base_url`, all other sites `site_base_url__<site>`. OnAir and Strawberry delegate the mirror to `OnAirSitePreferences` / `StrawberrySitePreferences` (`onair_mirror_index`, `onair_host`, Strawberry equivalents) instead of a URL key.

| Group | Base keys (`SettingsPreferenceKeys`) | Inheritance rule today |
|---|---|---|
| Mirror | `domain_name`, `selectedBaseUrl`, per-site base-url keys above | none; default from `SiteNetworks.forSite(site).defaultBaseUrl`; Hanime1 value `javchu.com` falls back to `last_hanime_domain` |
| Custom mirror | `use_custom_mirror_site`, `custom_mirror_site`, `append_custom_mirror_path` | none |
| Proxy | `proxy_type`, `proxy_ip`, `proxy_port` | a site **owns** its proxy only if its `proxy_type__<site>` key exists, otherwise it inherits Hanime1's |
| DoH | `use_doh`, `doh_preset`, `doh_custom_url`, `doh_bootstrap_ips`, `doh_timeout_seconds` | owned iff `use_doh__<site>` exists, else inherits Hanime1 |
| Hosts | `use_built_in_hosts`, `custom_hosts_data` | Javchu inherits Hanime1 until `use_built_in_hosts__javchu` exists; other sites own theirs |

`SiteNetworkPrefs` is 215 lines, 27 public functions, **104 call sites** outside itself:

### 1.4 Call sites per module

| Module | Files touching prefs | `Preferences.*` | `SiteNetworkPrefs.*` | raw SP handle |
|---|---:|---:|---:|---:|
| Blinkgirl | 1 | 1 | 1 | 0 |
| Buondua | 1 | 1 | 1 | 0 |
| Coomer | 2 | 2 | 1 | 1 |
| Coser | 2 | 2 | 1 | 1 |
| Cosplayboobs | 2 | 2 | 1 | 1 |
| Cosplaytele | 2 | 2 | 1 | 1 |
| FapFolder | 5 | 9 | 0 | 10 |
| FuckingSession | 3 | 3 | 1 | 1 |
| FullVideos | 2 | 2 | 1 | 1 |
| Hanime1 | 32 | 81 | 0 | 6 |
| HentaiMama | 9 | 38 | 1 | 36 |
| HornySimp | 3 | 3 | 1 | 1 |
| LeakGallery | 3 | 2 | 1 | 2 |
| MissAV | 18 | 55 | 3 | 22 |
| OnAir | 7 | 15 | 1 | 13 |
| RedGifs | 3 | 2 | 0 | 2 |
| RouVideo | 5 | 5 | 8 | 4 |
| Strawberry | 7 | 16 | 0 | 13 |
| StrawberryFields | 2 | 2 | 1 | 1 |
| SupJav | 2 | 2 | 1 | 1 |
| Thotvid | 3 | 3 | 1 | 1 |
| Wumaobi | 4 | 5 | 1 | 4 |
| XHamster | 5 | 7 | 1 | 6 |
| XXXTube | 3 | 3 | 1 | 1 |
| core (outside SitesHub) | 82 | 383 | 75 | 131 |
| **Total** | **208** | **646** | **104** | **260** |

Site-private stores that need their own migration decision (they use raw SP, not `Preferences.*`): `StrawberrySitePreferences`, `OnAirSitePreferences`, `StrawberryCredentialsStore`/`GithubDownloaderStore` (Strawberry and OnAir), `XHamsterSettings`, `FapFolderSecurePrefs`, `LeakGalleryAuth`, `RedGifsAuth`, every `*CookieJar` / `*Auth`, `HentaiMamaCardSettings`/`HentaiMamaVideoSettings`, each site's `*Settings.kt`, `HlsResumeStore`, `DownloadRetry`, `LocalPlaylistStore`, `AppLocale`, `AppearancePreferences`.

## 2. Phased plan (each phase builds, ships and can be reverted alone)

Constraints held in every phase: applicationId `com.yenaly.hani.extended` unchanged; SitesHub structure, `SiteNetworkPrefs` public API, `BackupManager` file format and `HanimeDownloadManagerV2` untouched unless the phase says so; no signing keys or tokens committed.

**Key technical problem to solve once.** ~646 `Preferences.*` call sites are synchronous and many run on OkHttp interceptor / worker threads (e.g. `SiteNetworkPrefs.baseUrl`), while DataStore is asynchronous. Upstream hides this behind Hilt-injected flows. HANiEX must keep synchronous reads during the migration, so the plan is: one `SettingsSnapshot` held in a `StateFlow`, filled by a single blocking read of DataStore in `Application.onCreate` (before any network call), then updated by a collector. Synchronous getters read the snapshot; setters write DataStore on an application scope and update the snapshot immediately (read-your-writes).

### Phase 0: Hilt plumbing only (no behavior change)
- Add versions to `gradle/libs.versions.toml`: hilt 2.60.1, androidx-hilt 1.4.0, datastore 1.1.7 (+ `datastore-core-okio` if used, as upstream does). Apply the Hilt Gradle plugin, `hilt-android`, `hilt-compiler` via **ksp**, `androidx-hilt-lifecycle-viewmodel-compose`, `androidx-hilt-work` only when Phase 3 needs it.
- Annotate the `Application` with `@HiltAndroidApp` and `MainActivity` with `@AndroidEntryPoint`. Add `di/AppModule.kt` providing only `@ApplicationContext Context`, an application `CoroutineScope`, and the existing `SharedPreferences`.
- Do **not** convert any ViewModel yet. Components that cannot be injected (OkHttp interceptors, cookie jars, objects) keep using the `Preferences` object.
- Exit criteria: `:app:assembleDebug` and `assembleRelease` green, APK size delta recorded (HANiEX is already about 41 MB vs about 19 MB for upstream), cold start unchanged.

### Phase 1: DataStore beside SharedPreferences, with legacy migration
- Add `logic/prefs/AppDataStore` (Preferences DataStore, file `app_settings`), `AppSettings`, and a **`LegacyKeyMapper`** that is the single place mapping typed settings to/from today's SP key strings (including the `__<site>` suffix rule). Adapt upstream `LegacySettingsMigration` (it already has SP and map readers).
- Migration is one-shot and **non-destructive**: copy every known key SP -> DataStore, guarded by a `settings_migrated_v1` flag stored in DataStore; leave SP intact. Unknown keys (site-private stores, future keys) are not copied and keep living in SP.
- `Preferences` becomes a facade over the snapshot. **Dual-write**: every setter writes DataStore and SP, so rollback to the previous release (SP only) still sees current values.
- Exit criteria: fresh install, upgrade-from-previous-APK install, and restore-from-old-backup all give identical `Preferences.*` values (golden-file unit test over all 123 members), no ANR on first launch (blocking read measured).

### Phase 2: move one site at a time
Order by risk, one PR per step, each independently shippable:
1. Sites with 1-3 call sites and only a `*Settings.kt`: Buondua, Blinkgirl, SupJav, Coser, Coomer, Cosplaytele, Cosplayboobs, HornySimp, Thotvid, XXXTube, FullVideos, FuckingSession, StrawberryFields, LeakGallery, RedGifs, Wumaobi.
2. RouVideo (8 `SiteNetworkPrefs` call sites, auth + cookie jar), XHamster and FapFolder (cookie jars, secure prefs, their own SP files).
3. HentaiMama (38 `Preferences.*`, 36 raw SP).
4. MissAV (55 `Preferences.*`, 22 raw SP, host settings screen).
5. OnAir and Strawberry (own `*SitePreferences`, GitHub downloader stores, mirror-index model).
6. Hanime1 last (81 `Preferences.*`, upstream-equivalent code, highest user traffic).
Per site: move its settings and mirror/proxy/DoH/hosts into the typed store, keep the site's cookie jar keys **byte-identical** (backup `cookieSectionOfKey` matches on key names/prefixes), inject via Hilt only where the consumer is a ViewModel/Composable entry point, otherwise use an `EntryPoint` accessor.

### Phase 3: core settings, workers, shared UI state
- Settings routes (`*SettingsRoute.kt`, `HomeSettingsUiStateBuilder`, `SettingsRouteUtils`), `AppLocale`, `AppearancePreferences`, `MainActivity` (about 35 core files with raw SP) to typed flows.
- Workers (`HanimeDownloadManagerV2`, `DownloadRetry`, `HlsResumeStore`, playlist downloader): use `androidx-hilt-work` or an `EntryPoint`; **do not change download behavior** (auto-retry in V2 stays).
- Optional, and only after approval: `SessionStore`/`AppSession`/`SessionActions`, `PagedListLoader` and `UiEffect` (63 ViewModels exist; converting all is a separate project). Task 3's `rememberUserRefreshFeedback` is intentionally Hilt-free so it does not depend on this phase.

### Phase 4: remove the old path (two releases after Phase 1)
- Stop dual-writing to SP; keep `LegacyKeyMapper` and the SP reader **permanently** for importing old backups. Delete `getSpValue/putSpValue` once unused. Keep SP data on disk until a later release (no deletion in this migration).

## 3. BackupManager compatibility

Current format: JSON `BackupData` (`version = 1`), `settings: Map<String, PreferenceValue>` = a flat dump of the **whole** SP file minus cookie keys, and `cookies` grouped by `Section` via `cookieSectionOfKey` (exact keys such as `login_cookie`, prefixes such as `missav_cf_`, `hm_cf_`, `hentaimama_user_`, `rouvideo_user_`, plus `xhamster_cookies_v1`, `onair_cookies_raw`, `strawberry_cookies_raw`). Import writes values straight into SP with `applyPrefs`.

Plan:
1. **Keep the on-disk format and `BACKUP_VERSION = 1`.** Export flattens the typed store through `LegacyKeyMapper` into the exact same key names, value types and `__<site>` suffixes, so a backup from the new build is importable by old builds and vice versa.
2. **Import** continues to parse the flat map; each key goes through `LegacyKeyMapper` into DataStore (and into SP while dual-write is on). Unknown keys are kept in a pass-through `extras` map and re-exported, so nothing is dropped between versions.
3. **Type safety on import:** values with a mismatching type (e.g. `Int` where `Boolean` expected) are skipped with a log line instead of crashing, mirroring upstream's `runCatching` readers.
4. Cookie sections are unchanged: cookie and auth keys stay in SP until their site is migrated, and the mapper keeps their key names when they move.
5. **Tests required before Phase 1 ships:** (a) golden backup JSON produced by the current release imports and re-exports byte-for-byte identical settings; (b) round-trip new -> old and old -> new; (c) section filtering (`SETTINGS`, `COOKIES_*`) still selects the same keys.

## 4. Per-site settings vs upstream's single global network settings

Upstream `AppSettings.network` is one `NetworkSettings` (domain, selected base URL, custom mirror, built-in hosts, backup media CDN, custom hosts data, DoH x5, proxy x3) for the single site it supports. Replacing `SiteNetworkPrefs` with that would collapse 25 sites into one proxy/DoH/mirror and remove per-site overrides, which HANiEX must not do.

Mapping:
- Keep upstream's `NetworkSettings` shape **unchanged** and use it as the value for Hanime1 (`SiteType.HANIME`), so Hanime1 code stays close to upstream and its legacy keys are the bare keys.
- Add `SiteNetworkSettings` = `Map<SiteType, NetworkSettingsOverride>` in the same DataStore. Each override has the same fields, but proxy, DoH and hosts are **nullable groups** (`null` = inherit from Hanime1). This replaces today's implicit rule "owned iff the `proxy_type__<site>` key exists" with an explicit, testable one; the mapper must translate key-presence to null/non-null in both directions.
- Preserve the special cases verbatim: Hanime1 `javchu.com` -> `last_hanime_domain` fallback, Javchu inheriting hosts until its own key exists, `selectedBaseUrl` being mirrored on Hanime1 writes, OnAir/Strawberry mirror index instead of URL.
- `SiteNetworkPrefs` keeps its 27 function signatures as a thin facade over the new store, so its 104 call sites do not change in this migration; only its body changes.
- Legacy key mapping stays `base` for Hanime1 and `base__<site>` otherwise, which is also what the backup flat map uses (section 3).
- Test: for every `SiteType` x every function, new facade output equals old `SiteNetworkPrefs` output for the same SP fixture.

## 5. Risks, rollback, estimate

| Risk | Mitigation |
|---|---|
| Blocking DataStore read at startup (ANR / slow cold start) | Single small file, read once on a background-priority thread started in `Application.onCreate`, measured with a macrobenchmark; fall back to SP values on timeout |
| Stale reads from OkHttp interceptors while a write is in flight | Snapshot updated synchronously on set (read-your-writes), DataStore persisted asynchronously |
| Per-site inheritance semantics change silently | Explicit nullable groups + the all-sites x all-functions equivalence test |
| Backup incompatibility | Format and keys frozen, golden-file tests, pass-through of unknown keys |
| Hilt + KSP build time / APK size growth | Measure in Phase 0; APK already 41 MB, so a size budget is set before merging |
| Workers/interceptors cannot be constructor-injected | `EntryPoint` accessors; no change to `HanimeDownloadManagerV2` logic |
| Site-private stores forgotten (cookies lost on migration) | Inventory 1.4 is the checklist; cookie key names frozen |

Rollback: Phases 0-3 dual-write, so reverting to the previous APK keeps all settings. Each phase is one revertible commit series on its own branch. The DataStore file can be deleted and re-created from SP by clearing `settings_migrated_v1` (kept in DataStore, so a debug action can reset it). Phase 4 is the only non-trivially reversible step and is deferred two releases.

Estimate in files touched (from the inventory: **208** existing files reference preferences, **126** of them in `SitesHub/`):

| Phase | New files | Edited files | Notes |
|---|---:|---:|---|
| 0 Hilt plumbing | 2-3 | 5-6 | `libs.versions.toml`, root + app `build.gradle.kts`, Application, MainActivity |
| 1 DataStore + migration | 5-6 | 4-5 | `Preferences.kt`, `SiteNetworkPrefs.kt`, `BackupManager.kt`, tests |
| 2 Sites | 0-5 | 126 | roughly the `SitesHub` files in the table above |
| 3 Core + workers | 0-3 | ~82 | core row in the table above |
| 4 Cleanup | 0 | 10-15 | delete old helpers, flags |
| **Total** | **~12-17** | **~188-228** | |

## 6. Open questions for approval

1. Convert ViewModels to `@HiltViewModel` in Phase 3, or keep ViewModel construction as is and use Hilt only for the stores?
2. OK to keep SP data on disk after Phase 4 (no deletion), for safety?
3. Acceptable APK-size budget for adding Hilt + DataStore given the existing 41 MB size?
4. Should upstream's `SessionStore`/`PagedListLoader`/`UiEffect` be in scope, or stay out of this migration?
