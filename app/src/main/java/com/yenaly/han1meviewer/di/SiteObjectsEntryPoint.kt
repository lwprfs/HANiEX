package com.yenaly.han1meviewer.di

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Bridge for per-site and app-level stateful classes that are injectable but are still reached from
 * code that is not (objects, composables, activities). Remove together with the matching companion
 * `instance()` once every caller injects them.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SiteObjectsEntryPoint {
    fun coomerRepo(): com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerRepo
    fun coomerThumbFallback(): com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerThumbFallback
    fun coserRepo(): com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserRepo
    fun coserStreamResolver(): com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserStreamResolver
    fun cosplayboobsRepo(): com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsRepo
    fun cosplayteleRepo(): com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleRepo
    fun cosplayteleStreamResolver(): com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleStreamResolver
    fun fapFolderAccountRepo(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderAccountRepo
    fun fapFolderAuthRepo(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderAuthRepo
    fun fapFolderCookieManager(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderCookieManager
    fun fapFolderCredentialStore(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderCredentialStore
    fun fapFolderNetworkRepo(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetworkRepo
    fun fapFolderProfileCache(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderProfileCache
    fun fapFolderProgressStore(): com.yenaly.han1meviewer.SitesHub.FapFolder.ui.video.FapFolderProgressStore
    fun fapFolderSessionCache(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderSessionCache
    fun fuckingSessionStreamResolver(): com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionStreamResolver
    fun hCacheManager(): com.yenaly.han1meviewer.HCacheManager
    fun hentaiMamaAccountRepo(): com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAccountRepo
    fun hentaiMamaAuth(): com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAuth
    fun hentaiMamaCardSettings(): com.yenaly.han1meviewer.SitesHub.HentaiMama.settings.HentaiMamaCardSettings
    fun hentaiMamaOptions(): com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaOptions
    fun hentaiMamaSeriesRepo(): com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaSeriesRepo
    fun hornySimpRepo(): com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo
    fun hornySimpStreamResolver(): com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpStreamResolver
    fun javDockStreamResolver(): com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockStreamResolver
    fun javDockWebSniffer(): com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockWebSniffer
    fun javGuruRepo(): com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo
    fun javGuruStreamResolver(): com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruStreamResolver
    fun javMostStreamResolver(): com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostStreamResolver
    fun leakGalleryAuth(): com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryAuth
    fun leakGalleryRepo(): com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryRepo
    fun leakGallerySession(): com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGallerySession
    fun localPlaylistStore(): com.yenaly.han1meviewer.logic.local.LocalPlaylistStore
    fun localWatchStore(): com.yenaly.han1meviewer.util.offline.LocalWatchStore
    fun missAvAccountRepo(): com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvAccountRepo
    fun missAvAuth(): com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvAuth
    fun missAvCloudflareCookieManager(): com.yenaly.han1meviewer.SitesHub.MissAV.cloudflare.MissAvCloudflareCookieManager
    fun missAvNetworkRepo(): com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetworkRepo
    fun missAvOptions(): com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvOptions
    fun missAvStreamResolver(): com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvStreamResolver
    fun onAirAuthProbe(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirAuthProbe
    fun onAirAuthRepo(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirAuthRepo
    fun onAirChatRepo(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirChatRepo
    fun onAirCookieManager(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirCookieManager
    fun onAirDownloadTags(): com.yenaly.han1meviewer.SitesHub.OnAir.ui.components.OnAirDownloadTags
    fun onAirGithubApi(): com.yenaly.han1meviewer.SitesHub.OnAir.github.GithubApi
    fun onAirGithubDownloaderRepo(): com.yenaly.han1meviewer.SitesHub.OnAir.github.GithubDownloaderRepo
    fun onAirGithubDownloaderStore(): com.yenaly.han1meviewer.SitesHub.OnAir.github.GithubDownloaderStore
    fun onAirMirrorStatusRepo(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirMirrorStatusRepo
    fun onAirProfileCache(): com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirProfileCache
    fun onAirStreamFetcher(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirStreamFetcher
    fun onAirSubtitleHelper(): com.yenaly.han1meviewer.SitesHub.OnAir.ui.video.OnAirSubtitleHelper
    fun onAirThumbCache(): com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirThumbCache
    fun onAirTorChecker(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirTorChecker
    fun perverZijaStreamResolver(): com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaStreamResolver
    fun pinnedTermStore(): com.yenaly.han1meviewer.logic.local.PinnedTermStore
    fun playlistDownloader(): com.yenaly.han1meviewer.worker.PlaylistDownloader
    fun redGifsAuth(): com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
    fun redGifsLoginFlow(): com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsLoginFlow
    fun redGifsRepo(): com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsRepo
    fun redGifsSession(): com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsSession
    fun rouVideoAccountRepo(): com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoAccountRepo
    fun rouVideoAuth(): com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoAuth
    fun rouVideoRepo(): com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoRepo
    fun shortsSessionCache(): com.yenaly.han1meviewer.ui.component.shorts.ShortsSessionCache
    fun strawberryAuthProbe(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryAuthProbe
    fun strawberryAuthRepo(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryAuthRepo
    fun strawberryChatRepo(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryChatRepo
    fun strawberryCookieManager(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryCookieManager
    fun strawberryCredentialsStore(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryCredentialsStore
    fun strawberryDownloadTags(): com.yenaly.han1meviewer.SitesHub.Strawberry.ui.components.StrawberryDownloadTags
    fun strawberryFieldsRepo(): com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsRepo
    fun strawberryFieldsStreamResolver(): com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsStreamResolver
    fun strawberryGithubApi(): com.yenaly.han1meviewer.SitesHub.Strawberry.github.GithubApi
    fun strawberryGithubDownloaderRepo(): com.yenaly.han1meviewer.SitesHub.Strawberry.github.GithubDownloaderRepo
    fun strawberryGithubDownloaderStore(): com.yenaly.han1meviewer.SitesHub.Strawberry.github.GithubDownloaderStore
    fun strawberryMirrorStatusRepo(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryMirrorStatusRepo
    fun strawberryProfileCache(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryProfileCache
    fun strawberryStreamFetcher(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryStreamFetcher
    fun strawberrySubtitleHelper(): com.yenaly.han1meviewer.SitesHub.Strawberry.ui.video.StrawberrySubtitleHelper
    fun strawberryThumbCache(): com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryThumbCache
    fun strawberryTorChecker(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryTorChecker
    fun supJavStreamResolver(): com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavStreamResolver
    fun updateManager(): com.yenaly.han1meviewer.logic.update.UpdateManager
    fun wumaobiAuth(): com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiAuth
    fun xHamsterAccountRepo(): com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterAccountRepo
    fun xHamsterAuth(): com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterAuth
    fun xHamsterMomentsRepo(): com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterMomentsRepo
    fun xHamsterPrefsRepo(): com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterPrefsRepo
    fun xHamsterSession(): com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterSession
    fun appearancePreferences(): com.yenaly.han1meviewer.AppearancePreferences
    fun appDataStore(): com.yenaly.han1meviewer.logic.prefs.AppDataStore
    fun downloadedQueue(): com.yenaly.han1meviewer.util.offline.DownloadedQueue
    fun imageDownloadTracker(): com.yenaly.han1meviewer.util.ImageDownloadTracker
    fun logRecorder(): com.yenaly.han1meviewer.util.LogRecorder
    fun mirrorLatency(): com.yenaly.han1meviewer.logic.network.MirrorLatency
    fun offlineDownloads(): com.yenaly.han1meviewer.util.offline.OfflineDownloads
    fun offlineGroups(): com.yenaly.han1meviewer.util.offline.OfflineGroups
    fun offlineMigration(): com.yenaly.han1meviewer.util.offline.OfflineMigration
    fun offlinePlaybackGuard(): com.yenaly.han1meviewer.util.offline.OfflinePlaybackGuard
    fun storageManager(): com.yenaly.han1meviewer.util.storage.StorageManager
    fun tagLocalizer(): com.yenaly.han1meviewer.util.TagLocalizer
    fun hDeltaUpdater(): com.yenaly.han1meviewer.logic.network.HDeltaUpdater
    fun missAvSubtitleHelper(): com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.MissAvSubtitleHelper
    fun appTranslation(): com.yenaly.han1meviewer.util.translation.AppTranslation
    fun downloadScanner(): com.yenaly.han1meviewer.util.DownloadScanner
    fun safFileManager(): com.yenaly.han1meviewer.util.SafFileManager
    fun hUpdater(): com.yenaly.han1meviewer.logic.network.HUpdater
    fun playerOrientation(): com.yenaly.han1meviewer.util.PlayerOrientation
    fun playlistSources(): com.yenaly.han1meviewer.worker.PlaylistSources
    fun localDownloadedCodes(): com.yenaly.han1meviewer.util.offline.LocalDownloadedCodes
    fun localVideoThumbnail(): com.yenaly.han1meviewer.ui.component.LocalVideoThumbnail
    fun fapFolderSessionGuard(): com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderSessionGuard
    fun fapFolderSecurePrefs(): com.yenaly.han1meviewer.SitesHub.FapFolder.common.FapFolderSecurePrefs
    fun fapFolderVideoPlaylist(): com.yenaly.han1meviewer.SitesHub.FapFolder.ui.video.FapFolderVideoPlaylist
    fun fapFolderLightboxChain(): com.yenaly.han1meviewer.SitesHub.FapFolder.ui.video.FapFolderLightboxChain
    fun fapFolderNavBridge(): com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderNavBridge
    fun fapFolderImageLocation(): com.yenaly.han1meviewer.util.FapFolderImageLocation
    fun siteDownloadClients(): com.yenaly.han1meviewer.util.SiteDownloadClients
    fun siteImageSaver(): com.yenaly.han1meviewer.util.SiteImageSaver
    fun downloadFailureStore(): com.yenaly.han1meviewer.util.DownloadFailureStore
    fun siteChromeVisibility(): com.yenaly.han1meviewer.ui.navigation.SiteChromeVisibility
    fun pipSupport(): com.yenaly.han1meviewer.ui.component.player.PipSupport
    fun streamFallback(): com.yenaly.han1meviewer.ui.component.player.StreamFallback
    fun buonduaRepo(): com.yenaly.han1meviewer.SitesHub.Buondua.data.remote.BuonduaRepo
    fun xHamsterRepo(): com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterRepo
    fun xHamsterUserRepo(): com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterUserRepo
    fun xXXTubeRepo(): com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote.XXXTubeRepo
    fun fullVideosRepo(): com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosRepo
    fun thotvidRepo(): com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidRepo
    fun fuckingSessionRepo(): com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionRepo
    fun hentaiMamaPlaylistRepo(): com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaPlaylistRepo
    fun cosplayboobsStreamResolver(): com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsStreamResolver
    fun xHamsterStreamResolver(): com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterStreamResolver
    fun strawberryFieldsWebSniffer(): com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsWebSniffer
    fun strawberryNetworkRepo(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetworkRepo
    fun onAirNetworkRepo(): com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirNetworkRepo
    fun hentaiMamaNetworkRepo(): com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetworkRepo
    fun offlineRepository(): com.yenaly.han1meviewer.util.offline.OfflineRepository
    fun localWatchRecorder(): com.yenaly.han1meviewer.util.offline.LocalWatchRecorder
    fun downloadSchedule(): com.yenaly.han1meviewer.worker.DownloadSchedule
    fun shizukuUpdateInstaller(): com.yenaly.han1meviewer.shizuku.ShizukuUpdateInstaller
    fun downloadRepair(): com.yenaly.han1meviewer.util.DownloadRepair
    fun downloadedVideoCheck(): com.yenaly.han1meviewer.util.offline.DownloadedVideoCheck
    fun offlineFs(): com.yenaly.han1meviewer.util.offline.OfflineFs
    fun clipboardVideoLinkGuard(): com.yenaly.han1meviewer.util.ClipboardVideoLinkGuard
    fun strawberryDailyViewLimit(): com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryDailyViewLimit
    fun strawberryDownloadedIds(): com.yenaly.han1meviewer.SitesHub.Strawberry.github.StrawberryDownloadedIds
    fun onAirDownloadedIds(): com.yenaly.han1meviewer.SitesHub.OnAir.github.OnAirDownloadedIds
    fun hentaiMamaHomeCategoryRepo(): com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.home.HentaiMamaHomeCategoryRepo
    fun coserWebSniffer(): com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserWebSniffer
    fun cosplayteleWebSniffer(): com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleWebSniffer
    fun crossSiteNavigator(): com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator

    companion object {
        fun get(context: Context): SiteObjectsEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                SiteObjectsEntryPoint::class.java,
            )
    }
}
