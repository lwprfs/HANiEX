# Phase 1 - DataStore beside SharedPreferences (UNBUILT, UNTESTED: no SDK/network in authoring sandbox)

New: logic/prefs/AppDataStore.kt, logic/prefs/LegacyKeyMapper.kt, test logic/prefs/LegacyKeyMapperTest.kt
Edited (on top of Phase 0): app/build.gradle.kts (+datastore, +datastore-core-okio), HanimeApplication.kt (AppDataStore.init(this))
Untouched: Preferences.kt, SiteNetworkPrefs.kt, BackupManager.kt (BACKUP_VERSION stays 1), HanimeDownloadManagerV2, all SP keys.

Design: SharedPreferences stays the source of truth. DataStore (files/datastore/legacy_prefs_mirror.json) is a one-way, non-destructive
mirror: full copy each start (flag settings_migrated_v1) + OnSharedPreferenceChangeListener for every later write (setters, raw
preferenceSp writers, BackupManager imports). Entries keyed by the exact legacy key + original type. init() never blocks.
Cookie/token/login keys are NOT mirrored (LegacyKeyMapper.isSensitiveKey; covers BackupManager's cookie rules).

Deviations from the plan text (reasons):
1. Reads do NOT move to a snapshot yet. ~241 raw preferenceSp call sites write SP directly; a snapshot read path would go stale for
   them. Reads move per site in Phase 2/3. Result: zero behaviour change, rollback to any older APK is trivially safe.
2. Dual-write is achieved by the change listener, not by editing every setter (all 123 members + raw writers covered at once).
3. No typed AppSettings model and no SiteNetworkSettings yet (nothing would read them). Per-site network settings are untouched,
   so no regression to a single global setting. The `__<site>` suffix needs no rule: keys are copied by literal name.
4. Golden test over all 123 Preferences members not written (needs a device/Robolectric). Added JVM test for the mapper instead.
5. Different file name than the plan's `app_settings`, to avoid a schema clash when the typed store arrives.
