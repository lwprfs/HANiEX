# HANiEX Hilt migration: status and remaining plan

Nothing in this repo has been compiled by the assistant. Build after each stage.

## Done (stages 1 to 6a)

| Stage | Scope |
|---|---|
| 1 | Gradle (`androidx.hilt`), `Configuration.Provider` + `HiltWorkerFactory`, WorkManager initializer removed |
| 2 | All 104 ViewModels `@HiltViewModel`; `viewModel()` replaced by `hiltViewModel()`; 3 workers `@HiltWorker`; activities, receivers, widget `@AndroidEntryPoint` |
| 3 | 30 Room databases + DAOs provided (`DatabaseModule`, `SitesHub/<Site>/di/`); `ServiceCreator`, `HanimeNetwork`; `Preferences`, `SettingsStore`; `NetworkRepo`, `SiteCheckIn`, `HAnalytics`, `BackupManager`, `NavigationManager`, `GlobalDialogs`, `PlaybackPriority` |
| 4 (this zip) | `DatabaseRepo`, `GlobalToasts`, `HanimeDownloadManagerV2` as `@Singleton` classes; `BaseViewModel.sub()` reflection removed; dispatcher qualifiers now injected; dead `HanimeDownloadManager` (V1) queued for deletion |

| 5 | CI build fixes (`NetworkRepo` companion `getString`; `Preferences.Companion.disablePredictiveBack`). All 44 `AndroidViewModel` / `BaseViewModel` classes moved to `ViewModel` with `@ApplicationContext Context`; `BaseViewModel` now extends `ViewModel` |

| 6a | First per-site conversion: `MissAvHistoryRepo` is a `@Singleton class` taking `MissAvHistoryDao`. `MissAvHistoryViewModel` and `UnifiedHistoryViewModel` inject it; `MissAvVideoScreen` reads through `MissAvHistoryViewModel`. New `di/SiteRepoEntryPoint` carries one accessor per converted repo. |

| 6b | Remaining 25 DAO-based `*HistoryRepo` objects converted to `@Singleton class` (constructor takes the site's history DAO): Blinkgirl, Buondua, Coomer, Coser, Cosplayboobs, Cosplaytele, FapFolder, FuckingSession, FullVideos, HentaiMama, HornySimp, JavDock, JavGuru, JavMost, LeakGallery, OnAir, PerverZija, RouVideo, Strawberry, StrawberryFields, SupJav, Thotvid, Wumaobi, XHamster, XXXTube. `init(context)`, `isInitialized`, `appContext` and lazy-DAO code deleted, all `X.init(...)` calls removed (incl. `HanimeApplication`, `FapFolderNavHost`, `UnifiedHistoryViewModel`). `UnifiedHistoryViewModel` and 14 other ViewModels inject the repos; composables and objects use `XHistoryRepo.get()` (companion bridge backed by `SiteRepoEntryPoint`, which now has one accessor per repo). Private `const val`s moved into each repo's companion. |

| 6c | 19 per-site `*CloudflareCookieManager` objects (Buondua, XHamster, XXXTube, FullVideos, Thotvid, Cosplayboobs, HentaiMama, FuckingSession, RouVideo, PerverZija, JavMost, Wumaobi, Cosplaytele, HornySimp, JavGuru, Coser, JavDock, Blinkgirl, SupJav) and 16 `SiteNetwork` objects (Buondua, XXXTube, FullVideos, Thotvid, Cosplayboobs, FuckingSession, PerverZija, JavMost, Cosplaytele, HornySimp, Coomer, JavGuru, Coser, JavDock, Blinkgirl, SupJav) are now `@Singleton class`es with `@Inject constructor`; each `*Network` takes its cookie manager by constructor injection. New `di/SiteNetworkEntryPoint` + a companion `get()` on each class keep the old static call shape (`XNetwork.get().service`). Still `object`: the `*CloudflareManager` verification objects and the big hand-written networks (OnAir, Strawberry, FapFolder, HentaiMama, XHamster, RouVideo, Wumaobi, MissAV, RedGifs, LeakGallery, StrawberryFields). |

| 6d | 23 per-site `*ImageLoader` objects (Blinkgirl, Buondua, Coomer, Coser, Cosplayboobs, Cosplaytele, FuckingSession, FullVideos, HentaiMama, HornySimp, JavDock, JavGuru, JavMost, LeakGallery, PerverZija, RedGifs, RouVideo, StrawberryFields, SupJav, Thotvid, Wumaobi, XHamster, XXXTube) are `@Singleton class`es. They receive their `*Network` and `*CloudflareCookieManager` (when those are already classes) by constructor injection. Callers are untouched: each class keeps a companion with forwarders for its public functions (`get(context)`, `downloadClient()`, `downloadHeaders()`, `buildGlobal()`, `reset()`, `isCoverUrl()`, `isCdnHost()`), backed by the new `di/SiteImageLoaderEntryPoint`. Private `const val`s moved into the companion. |

### Stage 6a: the per-site pattern (repeat for the other 28 history repos)
1. `object XHistoryRepo` becomes `@Singleton class XHistoryRepo @Inject constructor(private val dao: XHistoryDao)`. The `init(context)`, `isInitialized`, `appContext` and lazy-DAO code is deleted.
2. History ViewModels inject the repo (and the DAO if they query it directly). `UnifiedHistoryViewModel` gets one more constructor parameter per site.
3. Composables and objects that still call the repo statically get a read-through on the screen's ViewModel (`MissAvVideoScreen`) or a companion forwarder plus a `SiteRepoEntryPoint` accessor (`LocalWatchRecorder`, an `object`).
4. Delete every `XHistoryRepo.init(...)` call. `LocalWatchRecorder` and `UnifiedHistoryViewModel` hold most of them.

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
| 6 | **Per-site stateful objects** (about 90 left): hand-written `*Network`, `*CloudflareManager`, `*Auth`, `*Repo`, `*ImageLoader`, `*Session`, `*CookieManager`, Strawberry/OnAir chat, GitHub and Tor stores. Do one site at a time as `@Singleton class` + companion bridge. History screens call the repos from composables, so they need ViewModels first. | High volume |
| 6b | Other app-level objects: `AppLocale`, `HCacheManager`, `UpdateManager`, `LocalPlaylistStore`, `PinnedTermStore`, `ShortsSessionCache`, `HlsResumeStore`, `PlaylistDownloader`, `DownloadRetry`. | Medium |
| 7 | **Remove bridges:** companions on the converted classes (incl. the `XHistoryRepo.get()` companions and `SiteRepoEntryPoint`), `DatabaseEntryPoint` and the database `getInstance()` shims, `NetworkEntryPoint`, `CoreEntryPoint`, `ServicesEntryPoint`. Replace static calls in composables with ViewModel state or a root `CompositionLocal` (spec 3.6). | Large, mechanical |
| 8 | **Assisted injection** for route-argument ViewModels. None exist yet; first check how arguments reach them today. | Needs review |
| 9 | Re-run the acceptance checklist; delete leftovers with `cleanup_obsolete_files.sh --apply`. | Low |

## Allowed exceptions (stay `object`)
`*SearchHistoryRepo` (FapFolder, HentaiMama, MissAV, OnAir, Strawberry): stateless wrappers over `Preferences.preferenceSp`, no cache or Context. `SiteNetworks` (stateless table), `PlayerTuning` (stateless helpers, reads `PlaybackPriority` through its bridge), parsers, constants, mappers, extension files.

## Verify before stage 6
1. Build and run: download queue (pause, resume, retry), toasts, watch history, search history, keyframes, My List tabs (watch later and favourites).
2. Confirm backup export/import still round-trips.
