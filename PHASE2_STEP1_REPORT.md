# Phase 2, sub-step 1: settings snapshot + 16 low-risk sites (NOT BUILT, NOT RUN)

Authoring sandbox had no Android SDK, no Gradle, no network and no device. Nothing below was compiled or executed.
No git repository was provided, so there is no branch and no commit; commit the files in the zip yourself
(do NOT commit `changed_files.zip` from the repo root).

## Design note
1. Snapshot = `SettingsSnapshot`: immutable `Map<legacy key, value>` held in a `StateFlow` inside `SettingsStoreCore`. Keys are the exact legacy SharedPreferences names (incl. `<key>__<site lowercased>`).
2. Only managed keys are held (`SettingsKeys.isManaged`): every per-site network key (bare for Hanime1, suffixed otherwise), the mirror keys (`domain_name`, `selectedBaseUrl`, `last_hanime_domain`, `missav_base_url`, `hentaimama_base_url`, `javchu_base_url`, `site_base_url__*`), the 40 exact keys of the 14 `*Settings.kt` files, and `show_played_indicator`. Cookie/auth/token keys are never managed (`LegacyKeyMapper.isSensitiveKey`); they stay in SharedPreferences, untouched.
3. Inheritance is represented by key presence, exactly as before: a site owns proxy/DoH only if `proxy_type__<site>` / `use_doh__<site>` is in the snapshot, else it reads Hanime1's bare keys; Javchu reads Hanime1's hosts until `use_built_in_hosts__javchu` exists. No nullable-group model was introduced in this step (nothing needs it yet; equality with the old rule is by construction and tested).
4. Startup (`SettingsStore.init`, after `AppDataStore.init`): `runBlocking(IO) { withTimeoutOrNull(150 ms) { AppDataStore.read() } }`. Used only if the mirror exists and `settings_migrated_v1` is set; on timeout, failure, unfinished mirror or missing store the snapshot is built from `prefs.all` (what every read did before). Elapsed time and source are logged (tag `SettingsStore`) and kept in `SettingsStore.startupReport`.
5. Right after startup a background `reconcile()` makes SharedPreferences win over the mirror, so a stale mirror (rollback/restore) is visible for milliseconds at most. `SEED_FROM_DATASTORE = false` switches to SharedPreferences-only seeding.
6. Read-your-writes: `write()` writes the legacy backend and then publishes the new snapshot under one lock; reads are lock-free.
7. Dual-write: setter -> snapshot (now) -> SharedPreferences (`apply`, or `commit` for the SiteNetworkPrefs setters as before) -> DataStore mirror asynchronously through Phase 1's change listener. Rolling back to the previous APK sees current values.
8. Raw writers that bypass the setters (`Preferences.preferenceSp`, BackupManager import, `HomeSettingsRoute` for `show_played_indicator`) reach the snapshot through a SharedPreferences change listener that re-reads the current value.
9. `SiteNetworkPrefs` keeps its 27 public signatures as a facade over `SiteNetworkLogic` (old bodies moved over, reading the snapshot). OnAir/Strawberry still delegate their mirror to their own preferences.
10. No Hilt consumer exists in this step (`SiteNetworkPrefs` and the `*Settings` objects are read on arbitrary threads), so no `@Provides` / EntryPoint was added; `SettingsStore` is a process-wide object like `AppDataStore`. No ViewModel converted.

## Files
New (main): `logic/prefs/SettingsSnapshot.kt`, `SettingsKeys.kt`, `SettingsStoreCore.kt`, `SettingsStore.kt`, `logic/network/SiteNetworkLogic.kt`
Edited: `logic/network/SiteNetworkPrefs.kt` (facade), `HanimeApplication.kt` (+`SettingsStore.init`), `Preferences.kt` (only `showPlayedIndicator` getter + import),
and the 14 files `SitesHub/{Coser,Coomer,Cosplaytele,Cosplayboobs,HornySimp,Thotvid,XXXTube,FullVideos,FuckingSession,StrawberryFields,LeakGallery,RedGifs,Wumaobi,SupJav}/common/*Settings.kt` (one line each: `sp` now `SettingsStore.preferences`, import swapped).
Buondua and Blinkgirl have no `*Settings.kt`; their base URL already goes through the facade.
New (test): `logic/network/SiteNetworkEquivalenceTest.kt`, `logic/prefs/SettingsStoreCoreTest.kt`, `SettingsKeysTest.kt`, `SettingsBackupRoundTripTest.kt`
Untouched on purpose: BackupManager (byte-identical), HanimeDownloadManagerV2, every cookie jar/auth store (incl. Wumaobi, LeakGallery, RedGifs), RouVideo, XHamster, FapFolder, HentaiMama, MissAV, OnAir, Strawberry, Hanime1, AppModule, gradle files, applicationId, all SharedPreferences key names.

## Tests (written, NOT run)
- Equivalence: every `SiteType` (25) x all 21 read functions plus key naming; oracle is a verbatim copy of the old read code over an in-memory fake with SharedPreferences contains/typed-get semantics (in-memory fake, not Robolectric: new test dependencies could not be resolved offline). Fixtures: empty, Hanime1-only proxy/DoH, site-owned proxy, Javchu hosts with/without own key, `javchu.com` redirect to `last_hanime_domain`, OnAir/Strawberry delegation, 44 custom-mirror variants, 300 seeded random fixtures.
- Core: read-your-writes, dual-write incl. commit flag, remove/null, sensitive/unmanaged keys never in snapshot, batch publication, listener fold-in, out-of-order events, cleared-file event, SharedPreferences wins over a stale seed.
- Keys: the whitelist equals the `KEY_*` constants parsed from the 14 settings files (+`show_played_indicator`); no auth/cookie key managed; suffix rule for every site.
- Backup round-trip (flat settings of the previous format): raw import -> export is identical, snapshot holds exactly the managed subset, mirror mapping is lossless, new-format setter writes equal old-format writes. The real `BackupManager.export/import` is not exercised (needs Robolectric or a device).

## Behaviour differences / risks you should know about
1. A stored value of the wrong type for a managed key reads as the default; SharedPreferences threw `ClassCastException`. Key presence is kept, so inheritance is unaffected.
2. Raw writes from a background thread reach the snapshot when SharedPreferences' listener runs on the main thread (immediately if the writer is the main thread). Only `show_played_indicator` (settings UI) and backup import write managed keys that way; setter writes are immediate.
3. While SharedPreferences stays authoritative, seeding from DataStore saves nothing (SharedPreferences is loaded at startup anyway) and costs up to 150 ms of blocked main thread in the worst case. It is implemented because it was requested; measure it, and flip `SEED_FROM_DATASTORE` if it does not pay off.
4. `Preferences.showPlayedIndicator` now reads the snapshot; that getter is also used by Hanime1/OnAir/Strawberry, with the same values.
5. Compile risks I could not check: Kotlin overload of `SettingsEditor.apply()` next to stdlib `apply` (I avoided calling stdlib `apply` inside it), generic local function in the equivalence test, constant-condition warnings for `SEED_FROM_DATASTORE`.

## Results
- `:app:assembleDebug`: NOT RUN. `:app:testDebugUnitTest`: NOT RUN.
- APK size before/after: NOT MEASURED (no new dependencies were added; expected delta is a few KB of code).
- Cold start: NOT MEASURED. Use `adb logcat -s SettingsStore` after launch for the startup source and milliseconds.
- Device checks NOT DONE: app start, mirror file contents, upgrade install, per-site proxy/DoH/hosts/mirror change in the UI, backup export/import, rollback to the previous APK.
