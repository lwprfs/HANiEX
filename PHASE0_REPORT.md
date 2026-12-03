# Phase 0 - Hilt plumbing (UNBUILT: no SDK/network in the authoring sandbox)

Changed (5) + new (1):
- gradle/libs.versions.toml   : versions hilt 2.60.1, androidxHilt 1.4.0, datastore 1.1.7; libs hilt-android, hilt-compiler,
                                androidx-hilt-* and datastore (declared only); plugin com-google-dagger-hilt-android
- build.gradle.kts            : Hilt plugin + ksp declared `apply false` (same scope, as upstream)
- app/build.gradle.kts        : Hilt plugin, `hilt { enableAggregatingTask = false }` (as upstream), implementation(hilt-android), ksp(hilt-compiler)
- HanimeApplication.kt        : @HiltAndroidApp
- ui/activity/MainActivity.kt : @AndroidEntryPoint
- di/AppModule.kt (new)       : @ApplicationScope CoroutineScope, default SharedPreferences. Nothing injects them yet.

Deviations from the plan text:
- No `@ApplicationContext Context` provider: Hilt already supplies it; re-declaring = DuplicateBindings.
- androidx-hilt-* and datastore are in the catalog only, NOT in dependencies (unused until later phases; avoids APK growth).
Untouched: applicationId, SitesHub, SiteNetworkPrefs, BackupManager, HanimeDownloadManagerV2, SP keys, ViewModels.
Delete/do not commit: changed_files.zip at the repo root (stray, not in .gitignore).
