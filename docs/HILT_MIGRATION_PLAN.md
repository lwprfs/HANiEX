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

| 6e | **19 `*CloudflareManager`** objects (one per site) are `@Singleton class`es taking their `*CloudflareCookieManager`; the `*CloudflareInterceptor`s use `XCloudflareManager.get()`. **11 hand-written networks** (OnAir, Strawberry, FapFolder, HentaiMama, XHamster, RouVideo, Wumaobi, MissAv, RedGifs, LeakGallery, StrawberryFields) are `@Singleton class`es (context injected where needed); `OnAir/Strawberry/MissAv.init(context)` is gone (calls removed), `FapFolderNetwork.init` became `FapFolderNetwork.get().initialize()` (still restores cookies once). Callers use `XNetwork.get().member`. **45 per-site and app-level stateful objects** are `@Singleton class`es with a companion `instance()` backed by the new `di/SiteObjectsEntryPoint`: `*Auth`, `*AccountRepo`, `*AuthRepo`, `*AuthProbe`, `*Session`, `*ProfileCache`, `*ThumbCache`, `*CookieManager`, `*ChatRepo`, `*TorChecker`, `*CredentialsStore`, Github downloader (`GithubApi`, `GithubDownloaderRepo`, `GithubDownloaderStore`, OnAir and Strawberry copies), FapFolder stores/caches, `MissAvCloudflareCookieManager`, `HCacheManager`, `UpdateManager`, `LocalPlaylistStore`, `PinnedTermStore`, `PlaylistDownloader`, `LocalWatchStore`, `ShortsSessionCache` (the `internal` modifier was dropped from it and `ShortsWindowEntry`). Private `const val`s moved into each companion. The accessor is `instance()`, not `get()`, because several of these have their own `get(...)`. |

| 6f | **40 more per-site stateful objects** are `@Singleton class`es with companion `instance()` (accessors added to `di/SiteObjectsEntryPoint`): StrawberryDownloadTags, StrawberrySubtitleHelper, StrawberryMirrorStatusRepo, XHamsterMomentsRepo, XHamsterPrefsRepo, StrawberryFieldsStreamResolver, CosplayboobsRepo, HentaiMamaOptions, HentaiMamaSeriesRepo, LeakGalleryRepo, FuckingSessionStreamResolver, RouVideoRepo, OnAirDownloadTags, OnAirSubtitleHelper, OnAirMirrorStatusRepo, PerverZijaStreamResolver, MissAvOptions, MissAvNetworkRepo, JavMostStreamResolver, CosplayteleRepo, HornySimpStreamResolver, HornySimpRepo, CoomerThumbFallback, CoomerRepo, RedGifsRepo, RedGifsLoginFlow, JavGuruRepo, JavGuruStreamResolver, CoserRepo, JavDockWebSniffer, SupJavStreamResolver, StrawberryStreamFetcher, StrawberryFieldsRepo, HentaiMamaCardSettings, OnAirStreamFetcher, FapFolderNetworkRepo, MissAvStreamResolver, CosplayteleStreamResolver, CoserStreamResolver, JavDockStreamResolver. Multi-line `const val`s now move to the companion too. `= pkg.XName` assignments (`SiteDownloads`, `SiteLoginStatus`) got `.instance()`. |

| 6g | **29 more app-level stateful objects** are `@Singleton class`es with companion `instance()` (accessors added to `di/SiteObjectsEntryPoint`): AppearancePreferences, AppDataStore, DownloadedQueue, ImageDownloadTracker, LogRecorder, MirrorLatency, OfflineDownloads, OfflineGroups, OfflineMigration, OfflinePlaybackGuard, StorageManager, TagLocalizer, HDeltaUpdater, PlayerOrientation, PlaylistSources, LocalDownloadedCodes, LocalVideoThumbnail, FapFolderSessionGuard, FapFolderSecurePrefs, FapFolderVideoPlaylist, FapFolderLightboxChain, FapFolderNavBridge, FapFolderImageLocation, SiteDownloadClients, SiteImageSaver, DownloadFailureStore, SiteChromeVisibility, PipSupport, StreamFallback. Callers use `X.instance().member`; nested types and `const val`s stay reachable as `X.Nested` / `X.CONST` (consts moved to the companion). `internal` was dropped from `HDeltaUpdater`. |

| 6h | **29 more stateful objects** are `@Singleton class`es with companion `instance()` (accessors added to `di/SiteObjectsEntryPoint`): BuonduaRepo, XHamsterRepo, XHamsterUserRepo, XXXTubeRepo, FullVideosRepo, ThotvidRepo, FuckingSessionRepo, HentaiMamaPlaylistRepo, CosplayboobsStreamResolver, XHamsterStreamResolver, StrawberryFieldsWebSniffer, StrawberryNetworkRepo, OnAirNetworkRepo, HentaiMamaNetworkRepo, OfflineRepository, LocalWatchRecorder, DownloadSchedule, ShizukuUpdateInstaller, DownloadRepair, DownloadedVideoCheck, OfflineFs, ClipboardVideoLinkGuard, StrawberryDailyViewLimit, StrawberryDownloadedIds, OnAirDownloadedIds, HentaiMamaHomeCategoryRepo, CoserWebSniffer, CosplayteleWebSniffer, CrossSiteNavigator. Bare assignments such as `val repo = pkg.XRepo` now end in `.instance()`; `CrossSiteNavigator::siteLabel` became `CrossSiteNavigator.instance()::siteLabel`. Nested types and consts stay reachable as `X.Nested` / `X.CONST`. |

| 7a | **Hand-edited the objects the converter refused (5 of 7).** `HUpdater` is a `@Singleton class` (injected straight into `HUpdateWorker`; `NetworkRepo` uses `HUpdater.instance()`; `TAG`/`DEFAULT_BRANCH` moved to the companion). `MissAvSubtitleHelper` takes `@ApplicationContext`, builds its OkHttp client lazily, and its three `init(context)` calls are gone (including the one in `HanimeApplication`). `AppTranslation` is a `@Singleton class`; `SiteConfig` became an `inner class`; consts, `SUPPORTED_SITES` and `kindsFor` stay on the companion, so `Kind`/`Entry` imports and those two members need no caller change. `DownloadScanner` keeps `parseVideoFileName`/`parseInfo`/`normalizeQuality` on the companion (unit tests unchanged), the scan mutex is per instance. `SafFileManager` is a `@Singleton class` that gets `DownloadScanner` by constructor; `KEY_TREE_URI` stays on the companion; the two member imports (`scanAndImportHanimeDownloads`, `KEY_TREE_URI`) were replaced. New accessors in `di/SiteObjectsEntryPoint`: `hUpdater`, `missAvSubtitleHelper`, `appTranslation`, `downloadScanner`, `safFileManager`. |

| 7b | **First bridge removal: 21 site history screens.** Buondua, Blinkgirl, Coomer, Coser, Cosplayboobs, Cosplaytele, FuckingSession, FullVideos, HornySimp, JavDock, JavGuru, JavMost, LeakGallery, PerverZija, RouVideo, StrawberryFields, SupJav, Thotvid, Wumaobi, XHamster, XXXTube each get a small `@HiltViewModel` (`<Site>HistoryViewModel`, constructor-injects `<Site>HistoryRepo`, exposes `repo`). The history screens read it with `hiltViewModel<...>().repo` instead of `<Site>HistoryRepo.get()`. The `get()` companions stay: video/post screens, the `*Watched` helpers, settings screens, `LocalWatchRecorder` and `FapFolderNetworkRepo` still use them. |

| 7c | **History repo bridge removed.** `LocalWatchRecorder` constructor-injects all 24 history repos as `dagger.Lazy` (databases are still opened on first use, as before). `FapFolderNetworkRepo` injects `Lazy<FapFolderHistoryRepo>`. The 19 video/post screens, the FapFolder player, `HentaiMamaVideoScreen`, 7 `*Watched` helpers and the Strawberry/OnAir/FapFolder settings screens read the repo from their site's `*HistoryViewModel` (`repo`, or `fapFolderHistoryRepo`/`hentaiMamaHistoryRepo`/`strawberryHistoryRepo`/`onAirHistoryRepo`, now public). All 25 `<Site>HistoryRepo` companions with `get()` and `di/SiteRepoEntryPoint.kt` are gone (`cleanup_obsolete_files.sh --apply` deletes the entry point file). |

| 7d | **Database shim bridge removed.** The `getInstance(context)` / `getDatabase(context)` / `instance` accessors are gone from all 30 `@Database` classes and `di/DatabaseEntryPoint.kt` is deleted (`cleanup_obsolete_files.sh --apply` removes it). `BackupManager` and `SiteCheckIn` take every database they use as a `dagger.Lazy<XDatabase>` constructor parameter (30 and 28), so site databases still open on first use. `StorageManager`, `LocalDownloadedCodes`, `OfflineMigration`, `DownloadedQueue`, `StrawberryDownloadedIds` and `OnAirDownloadedIds` take `Lazy<HanimeDownloadDao>`. `HentaiMamaSeriesRepo` takes `Lazy<HentaiMamaSeriesDao>` (its `init(context)` and the one call in `HentaiMamaViewModel` are deleted). `DownloadViewModel`, `VideoViewModel` (also `CheckInRecordDao`) and the new `DownloadSettingsViewModel` expose the download DAO to `DownloadRoute`, `VideoRouteHostScreen` and `DownloadSettingsRoute`. `CheckInCalendarViewModel` injects `CheckInRecordDao`, `SideDishDao` and `WatchHistoryDao`. `CheckInWidgetProvider` has an `@Inject` `CheckInRecordDao`. `DownloadActionReceiver` uses the new `DatabaseRepo.HanimeDownload.loadAllDownloadingHanimeOnce()`. |

| 7f | **Static bridge calls inside Hilt-built classes removed.** In 196 `@HiltViewModel`, `@Singleton` and `@HiltWorker` classes (189 files) every `X.instance()` / `X.get()` call (1,101 sites) now uses a `private val x: dagger.Lazy<X>` constructor parameter. Lazy keeps the old create-on-first-use timing and cannot form cycles. Calls inside companions, `object`s and nested non-inner classes are untouched. 31 bridge accessors with no caller left were deleted along with their entry-point functions. The 49 that remain are still used by their own companion forwarders. Build-fix pass: removed a mangled import in `DownloadRoute`, moved `XHamsterStreamResolver.AUTO` back inside the class, moved the `Wumaobi` header constants into a companion, and injected `HentaiMamaNetwork` into `PlaylistDownloader`. About 1,280 call sites remain, mostly in composables, `object`s and Activities. |

| 7g | **`AppViewModel` is no longer an `object`.** It is a `@Singleton class AppViewModel` (injects `@ApplicationContext`, `Lazy<Preferences>`, `Lazy<NetworkRepo>`, `Lazy<HanimeDownloadManagerV2>`) that no longer extends `ViewModel`; its own scope reproduces `viewModelScope` and its init side effects still start on first request. New `AppStateViewModel` (`@HiltViewModel`, exposes `app`) serves `SettingsCategoryRouteScreen`, `UpdateStatusScreen` and `MainActivityContent`. `HanimeApplication` injects it as `Lazy`. The six Hanime1 ViewModels that used the `AppViewModel.csrfToken` member import (Comment, WatchLaterSub, OnlineWatchHistory, Video, MyPlayListV2, HomePage) inject `Lazy<AppViewModel>`; five keep a private `csrfToken` property that forwards to it, so their bodies are unchanged. `StrawberryFieldsImageHostInterceptor` is a `@Singleton class` injected into `StrawberryFieldsImageLoader` and `StrawberryFieldsRepo` (they share the one cache). |

| 7h | CI build fix: 7f had removed the `instance()` companion and entry-point accessor of `LocalVideoThumbnail`, `MissAvSubtitleHelper`, `OnAirDownloadTags` and `StrawberryDownloadTags` although top-level composables in their own files still call them. Restored all four (companion `instance()` plus `SiteObjectsEntryPoint` accessors). A scan of every `X.instance()` call in the tree found no other class without one. |

| 8 | `SiteImageLoaders` (the site to image-loader dispatcher) is a `@Singleton class` taking the 23 loaders as `Lazy`. `StorageManager` injects it; `UnifiedHistoryScreen` and `LocalPlaylistsScreen` read it through the new `SiteImageLoadersViewModel`. The 23 loader companions are still used by about 200 composable call sites. |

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

## Acceptance pass (measured on the stage 9 tree, read-only; nothing compiled by the assistant)

| Check | Result |
|---|---|
| `viewModel()` call sites left | 0 |
| `AndroidViewModel` references | 0 |
| `@HiltViewModel` files | 138 |
| Workers | 3 of 3 `@HiltWorker`; default WorkManager initializer removed; `HiltWorkerFactory` supplied |
| `@AndroidEntryPoint` files | 29 (all activities, receivers, widget provider) |
| Room databases provided by Hilt | 30 (`di/DatabaseModule`, `SitesHub/<Site>/di/`); no schema, name or version touched |
| `@Singleton` classes | 260 |
| `applicationId`, `enableAggregatingTask = false`, KSP-only Hilt | unchanged |
| Remaining top-level `object`s | 464, mostly parsers, constants, routes and stateless facades (allowed, 3.8) |
| Bridge uses still present | 1,020 companion `instance()` calls, 228 `EntryPoint.get(` calls, about 695 static `Preferences.` reads |
| Entry points still present | `SiteObjectsEntryPoint` (130 accessors), `SiteNetworkEntryPoint` (65), `SiteImageLoaderEntryPoint` (23), `ServicesEntryPoint` (10), `NetworkEntryPoint` (2), `CoreEntryPoint` (2) |

**Not complete against the spec:** the bridge removal (spec 3.5 note, 3.6, 3.7) is open. Every remaining bridge caller is a composable, Activity, `object` or lambda that Hilt does not construct, so each one needs a ViewModel field or a root `CompositionLocal`, chosen per call site because of `remember {}` and non-composable lambdas.

**Remaining work, by group (one build per group):**
1. Image loaders: about 200 call sites (`XImageLoader.get(...)`, `downloadClient()`, `downloadHeaders()`).
2. Site networks: 65 accessors.
3. Per-site and app-level objects: 130 accessors.
4. Core services (`ServicesEntryPoint`).
5. `Preferences` / `SettingsStore` / `ServiceCreator` / `HanimeNetwork` (`CoreEntryPoint`, `NetworkEntryPoint`), last.
6. `PlayerMediaControl` redesign; decision on the stateless `*Settings` facades.
7. After 1 to 6: delete the bridges, run `cleanup_obsolete_files.sh --apply`, re-run this table.

**Allowed exceptions that stay `object`:** `ActivityManager` (crash handler and Application lifecycle callbacks run outside Hilt), `AppLocale` (`attachBaseContext`), `HlsResumeStore`, `DownloadRetry`, `HFileManager`, `SiteNetworks`, `PlayerTuning`, `HentaiMamaParser`, `*SearchHistoryRepo` wrappers, parsers, constants, routes.

**Unverified without a build:** every stage after the last clean build, runtime ordering of `AppViewModel` start-up, Compose previews that touch `GlobalToasts`.

## Remaining (older table, superseded by the section above)

| Stage | Work | Risk |
|---|---|---|
| 6 | **Per-site stateful objects** (about 90 left): hand-written `*Network`, `*CloudflareManager`, `*Auth`, `*Repo`, `*ImageLoader`, `*Session`, `*CookieManager`, Strawberry/OnAir chat, GitHub and Tor stores. Do one site at a time as `@Singleton class` + companion bridge. History screens call the repos from composables, so they need ViewModels first. | High volume |
| 6b | Other app-level objects: `AppLocale`, `HCacheManager`, `UpdateManager`, `LocalPlaylistStore`, `PinnedTermStore`, `ShortsSessionCache`, `HlsResumeStore`, `PlaylistDownloader`, `DownloadRetry`. | Medium |
| 7 | **Remove bridges:** companions on the converted classes (incl. the `XHistoryRepo.get()` companions and `SiteRepoEntryPoint`), `NetworkEntryPoint`, `CoreEntryPoint`, `ServicesEntryPoint`. Replace static calls in composables with ViewModel state or a root `CompositionLocal` (spec 3.6). | Large, mechanical |
| 8 | **Assisted injection: checked, not needed.** No ViewModel constructor takes a route argument. Arguments reach ViewModels through function calls or `SavedStateHandle` (Setup, Hanime1 search, OnAir and Strawberry search), and Hilt supplies `SavedStateHandle` itself. The build already proves every `@HiltViewModel` constructor is satisfiable. | Closed |
| 9 | Re-run the acceptance checklist; delete leftovers with `cleanup_obsolete_files.sh --apply`. | Low |

## Next bridge-removal targets
- Done in 7d: `DatabaseEntryPoint` and the database shims.
- `XHistoryRepo.get()` in video/post screens (about 2 calls each), `*Watched` helpers, settings screens: add `repo` to each screen's existing ViewModel or a small one, as in 7b.
- `LocalWatchRecorder` (23 calls) and `FapFolderNetworkRepo`: inject the repos by constructor now that both are classes.
- `CoreEntryPoint` / `NetworkEntryPoint` cannot go until `Preferences` (about 700 static uses), `SettingsStore`, `ServiceCreator` and `HanimeNetwork` callers move to injection; do those last.

## Still `object` after 7a
Left on purpose, with the reason:
- `HFileManager`: no mutable state and no Context (it receives `Context` per call); path and file-name helpers plus constants. This is the "stateless utility" exception (spec 3.8). About 40 call sites would change for no behavioural gain.
- (done in 7g) `AppViewModel`: formerly a process-lifetime `object` that extends `BaseViewModel` and runs its `init` side effects (`pruneWork`, download manager init, login-state and update collectors) at first touch. Making it injectable changes when those start, so it needs its own change: move the work into an application-scoped service and keep a thin ViewModel for the update dialog.

Stateless `*Settings` / `*Preferences` preference facades, `*SearchHistoryRepo` wrappers, `DownloadLayout`, `DownloadFolderRegistry`, `PlayerUtils`, `PlayerKernelFactory`, `SiteImageLoaders` and similar helpers hold no cache or Context; they are treated as allowed exceptions.

## Allowed exceptions (stay `object`)
`AppLocale` (stateless; used from `attachBaseContext`, before injection), `HlsResumeStore` and `DownloadRetry` (stateless SharedPreferences facades),
`*SearchHistoryRepo` (FapFolder, HentaiMama, MissAV, OnAir, Strawberry): stateless wrappers over `Preferences.preferenceSp`, no cache or Context. `SiteNetworks` (stateless table), `PlayerTuning` (stateless helpers, reads `PlaybackPriority` through its bridge), parsers, constants, mappers, extension files.

## Verify before stage 6
1. Build and run: download queue (pause, resume, retry), toasts, watch history, search history, keyframes, My List tabs (watch later and favourites).
2. Confirm backup export/import still round-trips.
