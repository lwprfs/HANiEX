# Remaining plan items - round after your build + test pass

Your uploaded tree was byte-identical to the previous zip (no edits), so only new files are listed.

Added (NOT compiled, NOT run here; run `:app:testDebugUnitTest`):
- `logic/network/SiteNetworkSettings.kt`: the explicit model of plan section 4 (`ProxyGroup`/`DohGroup`/`HostsGroup`, nullable = inherit from Hanime1, Javchu hosts) and `SiteNetworkSettingsMapper` translating key presence <-> null/non-null in both directions. Additive: `SiteNetworkPrefs`/`SiteNetworkLogic` still answer every read.
- `test/.../SiteNetworkSettingsTest.kt`: for all 25 sites x 300 random fixtures, model inheritance and effective proxy/DoH/hosts values equal `SiteNetworkLogic`; read -> toChanges -> read round trip; null group removes keys; Javchu hosts; Hanime1 `selectedBaseUrl` mirroring; invalid inheritance rejected.

Still NOT done, and why:
1. Stop dual-writing to SharedPreferences (Phase 4): plan gates it two shipped releases after Phase 1; it is the only hard-to-reverse step and cannot be validated without a device. Not implemented.
2. `@HiltViewModel` for 63 ViewModels, `SessionStore`/`PagedListLoader`/`UiEffect`: plan open questions 1 and 4, still unanswered.
3. Needs a device/Robolectric: golden test over all 123 `Preferences` members, real `BackupManager` export/import, APK size, cold start, upgrade install, rollback check.
