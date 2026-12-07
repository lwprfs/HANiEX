# HANiEX Hilt migration: status and remaining plan

Nothing in this repo has been compiled by the assistant. Build after each stage.

## Done (stages 1 to 5)

| Stage | Scope |
|---|---|
| 1 | Gradle (`androidx.hilt`), `Configuration.Provider` + `HiltWorkerFactory`, WorkManager initializer removed |
| 2 | All 104 ViewModels `@HiltViewModel`; `viewModel()` replaced by `hiltViewModel()`; 3 workers `@HiltWorker`; activities, receivers, widget `@AndroidEntryPoint` |
| 3 | 30 Room databases + DAOs provided (`DatabaseModule`, `SitesHub/<Site>/di/`); `ServiceCreator`, `HanimeNetwork`; `Preferences`, `SettingsStore`; `NetworkRepo`, `SiteCheckIn`, `HAnalytics`, `BackupManager`, `NavigationManager`, `GlobalDialogs`, `PlaybackPriority` |
| 4 (this zip) | `DatabaseRepo`, `GlobalToasts`, `HanimeDownloadManagerV2` as `@Singleton` classes; `BaseViewModel.sub()` reflection removed; dispatcher qualifiers now injected; dead `HanimeDownloadManager` (V1) queued for deletion |

| 5 | CI build fixes (`NetworkRepo` companion `getString`; `Preferences.Companion.disablePredictiveBack`). All 44 `AndroidViewModel` / `BaseViewModel` classes moved to `ViewModel` with `@ApplicationContext Context`; `BaseViewModel` now extends `ViewModel` |

### Stage 5 details
- `BaseViewModel(application: Context)` keeps its protected `application` field, now typed `Context`, so subclass bodies are unchanged.
- Direct `AndroidViewModel` classes take `@ApplicationContext private val application: Context`; `getApplication()` became `application`.
- `AppViewModel` (an `object`) is untouched; it still passes the static `application`.

### Stage 4 details
- **Bridge pattern:** each class has a `companion object` that forwards to the Hilt instance through `ServicesEntryPoint`, so existing call sites compile unchanged. Remove the companions in stage 7.
- **`DatabaseRepo`:** nested objects became `HKeyframeRepo`, `SearchHistoryRepo`, `AdvancedSearchRepo`, `WatchHistoryRepo`, `HanimeDownloadRepo`. The companion keeps `DatabaseRepo.WatchHistory.xxx` etc. The two extension helpers moved to top level (`toDbString`, `toSearchOptionSet`); `SearchViewModel` has the one-line import change.
- **`GlobalToasts`:** uses `@MainDispatcher`. Compose previews that call `GlobalToasts.show` need Hilt, so they may not render in the IDE preview pane.
- **`HanimeDownloadManagerV2`:** uses `@IoDispatcher`; `MAX_CONCURRENT_DOWNLOAD_DEF` stays on the companion because `Preferences` reads it.
- **`MyListViewModel`:** `WatchLaterSubViewModel` and `FavSubViewModel` are now injected via `Provider` and registered with `adopt()`. They lost `@HiltViewModel` because Dagger forbids injecting `@HiltViewModel` classes into other classes. They stay lazy, as before.

## Remaining

| Stage | Work | Risk |
|---|---|---|
| 6 | **Per-site stateful objects** (about 150): `*HistoryRepo` (29, all share one shape: `init(context)` + lazy DAO), `*Network`, `*Auth`, `*Repo`, `*ImageLoader`, `*Session`, `*CookieManager`, Strawberry/OnAir chat, GitHub and Tor stores. Do one site at a time as `@Singleton class` + companion bridge. History screens call the repos from composables, so they need ViewModels first. | High volume |
| 6b | Other app-level objects: `AppLocale`, `HCacheManager`, `UpdateManager`, `LocalPlaylistStore`, `PinnedTermStore`, `ShortsSessionCache`, `HlsResumeStore`, `PlaylistDownloader`, `DownloadRetry`. | Medium |
| 7 | **Remove bridges:** companions on the converted classes, `DatabaseEntryPoint` and the database `getInstance()` shims, `NetworkEntryPoint`, `CoreEntryPoint`, `ServicesEntryPoint`. Replace static calls in composables with ViewModel state or a root `CompositionLocal` (spec 3.6). | Large, mechanical |
| 8 | **Assisted injection** for route-argument ViewModels. None exist yet; first check how arguments reach them today. | Needs review |
| 9 | Re-run the acceptance checklist; delete leftovers with `cleanup_obsolete_files.sh --apply`. | Low |

## Allowed exceptions (stay `object`)
`SiteNetworks` (stateless table), `PlayerTuning` (stateless helpers, reads `PlaybackPriority` through its bridge), parsers, constants, mappers, extension files.

## Verify before stage 6
1. Build and run: download queue (pause, resume, retry), toasts, watch history, search history, keyframes, My List tabs (watch later and favourites).
2. Confirm backup export/import still round-trips.
