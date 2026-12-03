# Phase 2 (steps 2-6), Phase 3, Phase 4 (NOT BUILT, NOT RUN)

The authoring sandbox had no Android SDK, no Kotlin compiler, no Gradle and no network. Nothing below
was compiled or executed, including the new tests. Build `:app:assembleDebug` and
`:app:testDebugUnitTest` first and fix any compile error before anything else.

## The idea (one mechanism instead of ~240 hand edits)
`Preferences.preferenceSp` used to be the real default SharedPreferences, and ~240 raw call sites across
the sites and core use it (plus KTX `edit { }`, listeners, `BackupManager`). It now returns
`SnapshotSharedPreferences`, a full `SharedPreferences` implementation:
- reads of every non-sensitive key come from the in-memory snapshot (no disk, lock-free);
- writes go snapshot first, then the real SharedPreferences (dual-write), then the DataStore mirror (Phase 1 listener);
- cookie / login / token / auth keys (`LegacyKeyMapper.isSensitiveKey`) are never in the snapshot and pass straight through to the real file, so every cookie jar and auth store keeps its key names and behaviour byte-identical;
- `getAll()` returns the real file, so `BackupManager.export` sees exactly what it saw; import goes through `edit()`, so it reaches snapshot + SP + mirror;
- listener registration is forwarded to the real file.
`SettingsKeys.isManaged` is now "not sensitive" (the same set the DataStore mirror copies), replacing the sub-step-1 whitelist (kept as `isManagedInSubStep1` for a superset test).

## Phase 2, steps 2-6: what each site gets
Done for all of RouVideo, XHamster, FapFolder, HentaiMama, MissAV, OnAir, Strawberry, Hanime1 because their settings, search-history repos, mirror/host screens and `Preferences.*` members all read `preferenceSp`:
- RouVideo/XHamster/HentaiMama/OnAir/Strawberry `*Settings` / `*SitePreferences` objects: no edit needed, now snapshot-backed (HentaiMama floats and OnAir mirror index included).
- Search-history repos (FapFolder, HentaiMama, MissAV, OnAir, Strawberry): snapshot-backed JSON strings, unchanged code.
- MissAV `MissAvHostSettingsScreen`, Hanime1 `VideoRouteContent`: their direct `PreferenceManager.getDefaultSharedPreferences` calls now use `SettingsStore.sharedPreferencesFor(context)`.
- Cookie jars / `*Auth` / `FapFolderSecurePrefs` / `LeakGalleryAuth` / `RedGifsAuth` / GitHub downloader stores: untouched on purpose (own files or sensitive keys).
- OnAir/Strawberry keep the mirror-index model; `SiteNetworkPrefs` public API unchanged.

## Phase 3
- `AppLocale`, `AppearancePreferences`, `MainActivity` (lock-screen flag): read through the snapshot-backed prefs.
- New `SettingsFlows.kt`: `booleanFlow/intFlow/stringFlow/floatFlow/longFlow/stringSetFlow` over `SettingsStore.flow`.
- Hilt: `AppModule` now provides the snapshot-backed `SharedPreferences` and `SettingsAccess`; new `SettingsEntryPoint` for non-injectable code (workers, interceptors, objects).
- Workers (`HanimeDownloadManagerV2`, `DownloadRetry`, `HlsResumeStore`) NOT edited: no behaviour change, auto-retry intact. `DownloadRetry`/`HlsResumeStore`/`SiteDownloads`/`LocalPlaylistStore` use their own SP files (not settings) and stay as they are.
- Not done (plan marks them optional / awaiting your answer): `@HiltViewModel` conversion of the 63 ViewModels, `SessionStore`/`PagedListLoader`/`UiEffect`. Open questions 1, 3 and 4 of the plan are still unanswered; I did not guess.

## Phase 4
Done (reversible cleanup):
- `util/Preferences.kt` (`getSpValue`/`putSpValue`, Java-serialization fallback) deleted. Its 7 `Preferences` members and `HomePageViewModel` now use `logic/prefs/LegacyFilePrefs`, typed, same files (`<package>` and `setting_pref`) and same keys, so rollback still works.
- `AppDataStore.resetMigrationFlag(context)` (the debug/recovery action from plan section 5).
- `LegacyKeyMapper` and the SharedPreferences reader are kept permanently, as planned. SP data stays on disk (open question 2: kept, nothing deleted).
- `.gitignore`: `changed_files.zip`, `*.patch`.
NOT done on purpose: stopping the dual-write to SharedPreferences. The plan gates it two releases after Phase 1 and calls it the only non-trivially reversible step; no release has shipped since. Until then rolling back to any older APK keeps working. Switching it off later means: managed keys written to DataStore only, snapshot seeded from DataStore without the SP `reconcile()`, `BackupManager.getAll` read from the snapshot.

## Tests (written, NOT run)
New: `SnapshotSharedPreferencesTest` (typed reads, sensitive pass-through, edit/remove/clear semantics, commit, getAll, listeners), `SettingsFlowsTest`. Updated: `SettingsStoreCoreTest` (fake backend returns Boolean; wider managed set; all value types; publish-before-write; rollback on backend failure; set copies), `SettingsKeysTest` (superset of sub-step 1; cookie/auth keys of every migrated site never managed). Not covered (needs Robolectric or a device): the real `BackupManager`, the real SharedPreferences, Hilt graph.

## Behaviour differences / risks
1. A wrong-typed stored value reads as the default (SharedPreferences threw `ClassCastException`).
2. A write that bypasses the wrapper (none left in the app; `reconcile` and the SP listener cover it) reaches the snapshot when SP's listener runs, on the main thread.
3. The snapshot now holds all ~86+ non-sensitive keys including search-history JSON (30 entries per site); memory cost is the same order as SharedPreferences' own in-memory map.
4. Snapshot is published before the SP write (was after) so listeners that read back see the new value; a failing write rolls the snapshot back.
5. Compile risks I could not check: property `sharedPreferences` + function `sharedPreferencesFor` in `SettingsStore`; anonymous `SharedPreferences.Editor` covariant returns; `@EntryPoint` + `EntryPointAccessors` imports (`hilt-android`); `Preferences.kt` may now have an unused `applicationContext` import (warning only).
6. APK size, cold start, `adb logcat -s SettingsStore`, upgrade-install, backup export/import and rollback checks: NOT DONE.

## Delete before committing
`changed_files.zip` and `phase1_on_top_of_phase0.patch` at the repo root (stray hand-off files).
