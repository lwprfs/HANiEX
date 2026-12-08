package com.yenaly.han1meviewer.worker

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import android.util.Log
import com.yenaly.han1meviewer.HCacheManager
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.local.LocalPlaylistItem
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.ui.component.GlobalDialogs
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.FapOwnerKind
import com.yenaly.han1meviewer.util.logId
import com.yenaly.han1meviewer.util.offline.OfflineFs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import dagger.Lazy

private fun suffixOf(url: String): String {
    val path = (runCatching { java.net.URI(url).path }.getOrNull()
        ?: url.substringBefore('?')).lowercase()
    return if (path.contains(".m3u8")) "ts"
    else path.substringAfterLast('.', "").takeIf { it.length in 2..4 } ?: "mp4"
}

@Singleton
class PlaylistDownloader @Inject constructor(
    private val hCacheManager: Lazy<HCacheManager>,
    private val offlineFs: Lazy<OfflineFs>,
    private val hentaiMamaNetwork: Lazy<com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork>,
) {


    data class Item(
        val site: SiteType,
        val code: String,
        val title: String = "",
        val coverUrl: String? = null,
        val webUrl: String? = null,
    )

    data class Progress(val done: Int, val total: Int)

    private class Video(
        val videoCode: String,
        val url: String,
        val quality: String,
        val title: String,
        val coverUrl: String,
        val suffix: String = suffixOf(url),
        val info: HanimeVideo? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val jobs = ConcurrentHashMap<String, Job>()

    private val _progress = MutableStateFlow<Map<String, Progress>>(emptyMap())
    val progress: StateFlow<Map<String, Progress>> = _progress.asStateFlow()

    fun itemOf(item: LocalPlaylistItem): Item? = item.siteType?.let {
        Item(it, item.videoCode, item.title, item.coverUrl, item.webUrl)
    }

    fun start(context: Context, key: String, name: String, load: suspend () -> List<Item>) {
        if (jobs[key]?.isActive == true) return
        val app = context.applicationContext
        if (!offlineFs.get().isReady(app)) {
            toast(app.getString(R.string.pl_dl_no_folder), GlobalToasts.ToastLevel.WARNING)
            return
        }
        toast(
            app.getString(if (mutex.isLocked) R.string.pl_dl_busy else R.string.pl_dl_preparing, name),
            GlobalToasts.ToastLevel.INFO,
        )
        _progress.update { it + (key to Progress(0, 0)) }
        val job = scope.launch {
            try {
                mutex.withLock { run(app, key, name, load) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "playlist load failed", e)
                toast(
                    app.getString(R.string.pl_dl_load_failed, e.message ?: e.javaClass.simpleName),
                    GlobalToasts.ToastLevel.ERROR,
                )
            }
        }
        jobs[key] = job
        job.invokeOnCompletion {
            jobs.remove(key, job)
            _progress.update { it - key }
        }
    }

    fun cancel(context: Context, key: String) {
        jobs[key]?.cancel()
        toast(context.getString(R.string.pl_dl_cancelled), GlobalToasts.ToastLevel.INFO)
    }

    private fun toast(text: String, level: GlobalToasts.ToastLevel) {
        scope.launch(Dispatchers.Main) { GlobalToasts.show(text, level = level) }
    }

    private suspend fun run(
        context: Context,
        key: String,
        name: String,
        load: suspend () -> List<Item>,
    ) {
        val items = load().distinctBy { "${it.site}|${it.code}" }
        if (items.isEmpty()) {
            toast(context.getString(R.string.pl_dl_empty), GlobalToasts.ToastLevel.INFO)
            return
        }
        val groupId = if (Preferences.downloadAutoGroup && items.size > 1 && name.isNotBlank()) {
            DatabaseRepo.HanimeDownload.findGroupByName(name)?.id
                ?: DatabaseRepo.HanimeDownload.createNewGroup(name).toInt()
        } else null
        var added = 0
        var skipped = 0
        val failed = mutableListOf<String>()
        items.forEachIndexed { index, item ->
            kotlin.coroutines.coroutineContext.ensureActive()
            _progress.update { it + (key to Progress(index, items.size)) }
            try {
                if (DatabaseRepo.HanimeDownload.find(dishCodeOf(item.site, item.code)) != null) {
                    skipped++
                } else {
                    val videos = withTimeoutOrNull(RESOLVE_TIMEOUT) { resolve(context, item) }
                        ?: throw IOException(context.getString(R.string.download_error_timeout))
                    videos.forEach { if (enqueue(context, it, groupId)) added++ else skipped++ }
                    delay(300L)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "resolve failed: ${item.code.logId()}", e)
                failed += item.title.ifBlank { item.code }.take(60) + " — " +
                        (e.message ?: e.javaClass.simpleName)
            }
        }
        var summary = context.getString(R.string.pl_dl_result, name, added, skipped, failed.size)
        if (failed.isNotEmpty()) {
            summary += "\n\n" + failed.take(8).joinToString("\n")
            if (failed.size > 8) summary += "\n…"
        }
        withContext(Dispatchers.Main) {
            GlobalDialogs.show(
                GlobalDialogs.ConfirmRequest(
                    title = context.getString(R.string.pl_dl_result_title),
                    message = summary,
                    confirmText = context.getString(R.string.pl_dl_ok),
                    onConfirm = {},
                )
            )
        }
    }

    private fun dishCodeOf(site: SiteType, code: String): String =
        if (site == SiteType.HANIME || site == SiteType.JAVCHU) code
        else SiteCheckIn.dishCode(site, code)

    private suspend fun enqueue(context: Context, video: Video, groupId: Int?): Boolean {
        if (DatabaseRepo.HanimeDownload.find(video.videoCode) != null) return false
        DatabaseRepo.HanimeDownload.insert(
            HanimeDownloadEntity(
                groupId = groupId
                    ?: DatabaseRepo.HanimeDownload.groupIdForVideoCode(video.videoCode),
                coverUrl = video.coverUrl,
                coverUri = null,
                title = video.title,
                addDate = System.currentTimeMillis(),
                videoCode = video.videoCode,
                videoUri = "pending.${video.suffix}",
                quality = video.quality,
                videoUrl = video.url,
                length = 0,
                downloadedLength = 0,
                state = DownloadState.Queued,
            )
        )
        HanimeDownloadManagerV2.addTask(
            HanimeDownloadWorker.Args(
                quality = video.quality,
                downloadUrl = video.url,
                videoType = video.suffix,
                hanimeName = video.title,
                videoCode = video.videoCode,
                coverUrl = video.coverUrl,
                groupId = groupId,
            )
        )
        video.info?.let {
            hCacheManager.get().saveHanimeVideoInfoDetached(context, video.videoCode, it)
        }
        return true
    }

    private fun <T> VideoLoadingState<T>.require(context: Context): T = when (this) {
        is VideoLoadingState.Success -> info
        is VideoLoadingState.Error -> throw throwable
        else -> throw IOException(context.getString(R.string.pl_dl_no_video))
    }

    private suspend fun resolve(context: Context, item: Item): List<Video> {
        val code = item.code
        fun noVideo(): Nothing = throw IOException(context.getString(R.string.pl_dl_no_video))

        fun video(
            url: String?,
            quality: String,
            title: String,
            cover: String?,
            dishCode: String = dishCodeOf(item.site, code),
        ): List<Video> {
            if (url.isNullOrBlank()) noVideo()
            return listOf(
                Video(
                    videoCode = dishCode,
                    url = url,
                    quality = quality.ifBlank { "default" },
                    title = title.ifBlank { item.title.ifBlank { code } },
                    coverUrl = cover?.takeIf { it.isNotBlank() } ?: item.coverUrl.orEmpty(),
                )
            )
        }

        return when (item.site) {
            SiteType.HANIME, SiteType.JAVCHU -> {
                val info = com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
                    .getHanimeVideo(code)
                    .first { it !is VideoLoadingState.Loading }
                    .require(context)
                val quality = info.videoUrls.keys
                    .firstOrNull { it.equals(Preferences.videoQuality, ignoreCase = true) }
                    ?: info.videoUrls.keys.firstOrNull()
                    ?: noVideo()
                val link = info.videoUrls[quality] ?: noVideo()
                listOf(
                    Video(
                        videoCode = code, url = link.link, quality = quality,
                        title = info.title, coverUrl = info.coverUrl,
                        suffix = link.suffix, info = info,
                    )
                )
            }

            SiteType.HENTAIMAMA -> resolveHentaiMama(context, item).let { (url, quality) ->
                video(url, quality, item.title, item.coverUrl)
            }

            SiteType.MISSAV -> {
                val path = item.webUrl
                    ?.let { runCatching { java.net.URI(it).path }.getOrNull() }
                    ?.takeIf { it.length > 1 } ?: "/en/$code"
                val info = com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetworkRepo.instance()
                    .getVideoDetail(path)
                    .first { it !is VideoLoadingState.Loading }
                    .require(context)
                val direct = info.videoUrl?.takeIf { it.isNotBlank() } ?: noVideo()
                val resolver = com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvStreamResolver.instance()
                val streams = resolver.resolve(resolver.toMasterUrl(direct))
                val label = resolver.pickLabel(Preferences.missAvPreferredQuality, streams)
                video(
                    streams.downloadUrlFor(label), streams.downloadLabelFor(label),
                    info.title, info.coverUrl,
                )
            }

            SiteType.XHAMSTER -> {
                val repo = com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterRepo.instance()
                val detail = repo.detail(code).getOrThrow()
                val streams = repo.resolveStreams(detail)
                val target = com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterSettings
                    .preferredQuality.removeSuffix("p").toIntOrNull()
                val chosen = (if (target == null) null else
                    streams.filter { it.height in 1..target }.maxByOrNull { it.height })
                    ?: streams.firstOrNull { it.height == 0 }
                    ?: streams.maxByOrNull { it.height }
                    ?: noVideo()
                video(chosen.url, chosen.label, detail.title, detail.coverUrl)
            }

            SiteType.XXXTUBE -> {
                val detail = com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote.XXXTubeRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: noVideo()
                video(source.url, source.label, detail.title, detail.coverUrl)
            }

            SiteType.COSPLAYPORNTUBE -> {
                val detail = com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: noVideo()
                video(source.url, source.label, detail.title, detail.coverUrl)
            }

            SiteType.THOTVID -> {
                val detail = com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: noVideo()
                video(source.url, source.label, detail.title, detail.coverUrl)
            }

            SiteType.FUCKINGSESSION -> {
                val detail = com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: noVideo()
                video(source.url, source.label, detail.title, detail.coverUrl)
            }
            SiteType.HORNYSIMP -> {
                val detail = com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.firstOrNull() ?: noVideo()
                video(source.url, source.label, detail.title, detail.coverUrl)
            }

            SiteType.FULLVIDEOS -> {
                val detail = com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosRepo.instance()
                    .detail(code).getOrThrow()
                val target = com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosSettings
                    .preferredQuality.removeSuffix("p").toIntOrNull() ?: 1080
                val sorted = detail.sources.sortedByDescending { it.height }
                val source = sorted.firstOrNull { it.height in 1..target }
                    ?: sorted.lastOrNull() ?: noVideo()
                video(source.url, source.label, detail.title, detail.coverUrl)
            }

            SiteType.WUMAOBI -> {
                val detail = com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiRepo
                    .detail(code).getOrThrow()
                val high = com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiSettings
                    .preferredQuality == "High"
                val source = detail.sources.firstOrNull { it.hq == high }
                    ?: detail.sources.firstOrNull() ?: noVideo()
                video(source.url, source.label, detail.title, detail.coverUrl)
            }

            SiteType.JAVMOST -> {
                val detail = com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostRepo
                    .detail(code).getOrThrow()
                for (server in detail.servers) {
                    val stream = try {
                        com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostStreamResolver.instance()
                            .resolve(detail, server).firstOrNull()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "server ${server.name} failed", e)
                        null
                    } ?: continue
                    com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return video(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                noVideo()
            }

            SiteType.PERVERZIJA -> {
                val detail = com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
                    .detail(code).getOrThrow()
                val stream = com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaRepo
                    .streams(detail).firstOrNull() ?: noVideo()
                com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                video(stream.url, stream.label, detail.title, detail.coverUrl)
            }

            SiteType.JAVDOCK -> {
                val javDock = com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockStreamResolver.instance()
                val detail = com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockRepo
                    .detail(code).getOrThrow()
                var stream: com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockStream? = null
                for (playerUrl in javDock.playerUrls(detail)) {
                    stream = javDock.resolve(detail, playerUrl).firstOrNull()
                    if (stream != null) break
                }
                val found = stream ?: noVideo()
                com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork.get()
                    .rememberStreamReferer(code, found.referer)
                video(found.url, found.label, detail.title, detail.coverUrl)
            }

            SiteType.JAVGURU -> {
                val detail = com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo.instance()
                    .detail(code).getOrThrow()
                for (server in detail.servers) {
                    val stream = try {
                        com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruStreamResolver.instance()
                            .resolve(detail, server).firstOrNull()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "server ${server.name} failed", e)
                        null
                    } ?: continue
                    com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return video(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                noVideo()
            }

            SiteType.SUPJAV -> {
                val settings = com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavSettings
                val supported = com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
                    .SUPPORTED_SERVERS
                val detail = com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavRepo
                    .detail(code).getOrThrow()
                val usable = detail.servers.filter { server ->
                    supported.any { it.equals(server.name, ignoreCase = true) }
                }
                val ordered = usable.filter { settings.isServerEnabled(it.name) }
                    .ifEmpty { usable }
                    .sortedBy { settings.serverRank(it.name) }
                for (server in ordered) {
                    val stream = try {
                        com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavStreamResolver.instance()
                            .resolve(server).firstOrNull()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "server ${server.name} failed", e)
                        null
                    } ?: continue
                    com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return video(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                noVideo()
            }

            SiteType.ROUVIDEO -> {
                val detail = com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoRepo.instance()
                    .detail(code).getOrThrow()
                video(
                    com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
                        .absolute(detail.streamPath),
                    "", detail.displayTitle, detail.coverUrl,
                )
            }

            SiteType.COSPLAYTELE -> {
                val detail = com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleRepo.instance()
                    .detail(code).getOrThrow()
                val ref = detail.videos.firstOrNull() ?: noVideo()
                val resolver = com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleStreamResolver.instance()
                val stream = resolver.choose(
                    resolver.resolve(ref, detail.pageUrl),
                    com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleSettings.preferredQuality,
                ) ?: noVideo()
                com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                video(stream.url, stream.label, detail.title, detail.coverUrl)
            }

            SiteType.COSPLAYBOOBS -> {
                val detail = com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsRepo.instance()
                    .detail(code).getOrThrow()
                val ref = detail.videos.firstOrNull() ?: noVideo()
                val resolver = com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsStreamResolver.instance()
                val stream = resolver.choose(
                    resolver.resolve(ref, detail.pageUrl),
                    com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsSettings.preferredQuality,
                ) ?: noVideo()
                com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                video(stream.url, stream.label, detail.title, detail.coverUrl)
            }

            SiteType.BLINKGIRL -> noVideo()

            SiteType.COSER -> {
                val detail = com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserRepo.instance()
                    .detail(code).getOrThrow()
                val ref = detail.videos.firstOrNull() ?: noVideo()
                val resolver = com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserStreamResolver.instance()
                val stream = resolver.choose(
                    resolver.resolve(ref, detail.pageUrl, 0),
                    com.yenaly.han1meviewer.SitesHub.Coser.common.CoserSettings.preferredQuality,
                ) ?: noVideo()
                com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserNetwork.get()
                    .rememberStreamReferer(code, stream.referer)
                video(stream.url, stream.label, detail.title, detail.coverUrl)
            }

            SiteType.STRAWBERRYFIELDS -> {
                val repo = com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsRepo.instance()
                val detail = repo.detail(code).getOrThrow()
                for (ref in detail.videos) {
                    val stream = try {
                        val embed = ref.url.ifBlank { repo.embedFor(detail, ref.mirrorId) }
                        com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsStreamResolver.instance()
                            .resolve(embed, detail.pageUrl)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "mirror failed", e)
                        continue
                    }
                    com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsNetwork.get()
                        .rememberStreamReferer(code, stream.referer)
                    return video(stream.url, stream.label, detail.title, detail.coverUrl)
                }
                noVideo()
            }

            SiteType.COOMER -> {
                val detail = com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerRepo.instance()
                    .detail(code).getOrThrow()
                video(detail.videos.firstOrNull(), "", detail.title, detail.coverUrl)
            }

            SiteType.LEAKGALLERY -> {
                val detail = com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryRepo.instance()
                    .detail(code).getOrThrow()
                video(
                    detail.mediaUrl.takeIf { detail.hasVideo }, "",
                    detail.title, detail.coverUrl,
                )
            }

            SiteType.ONAIR -> {
                val fetcher = com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirStreamFetcher.instance()
                val quality = com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirSitePreferences
                    .preferredQuality
                val stream = fetcher.fetch(code, quality) ?: fetcher.fetch(code, "original")
                video(stream?.url, quality, item.title, item.coverUrl)
            }

            SiteType.STRAWBERRY -> {
                val fetcher = com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryStreamFetcher.instance()
                val quality = com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberrySitePreferences
                    .preferredQuality
                val stream = fetcher.fetch(code, quality) ?: fetcher.fetch(code, "original")
                video(stream?.url, quality, item.title, item.coverUrl)
            }

            SiteType.FAPFOLDER -> {
                val repo = com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetworkRepo.instance()
                val post = repo.getPostDetail(code)
                    .first { it !is VideoLoadingState.Loading }
                    .require(context)
                val media = post.primaryVideo?.takeIf { it.playUrl.isNotBlank() } ?: noVideo()
                val url = if (!media.playUrl.contains("/video/play")) {
                    media.playUrl.replace("&amp;", "&")
                } else {
                    val state = repo.resolveVideoPlayUrl(media.playUrl)
                        .first { it !is WebsiteState.Loading }
                    (state as? WebsiteState.Success)?.info
                }
                val folder = DownloadLayout.fapFolderVideoCode(
                    if (post.author.isGroupAuthor) FapOwnerKind.GROUP else FapOwnerKind.PROFILE,
                    post.author.displayName.ifBlank {
                        post.author.groupSlug ?: post.author.username
                    },
                    post.postId,
                ).substringBeforeLast('/')
                video(
                    url, "default", item.title, media.posterUrl,
                    dishCode = SiteCheckIn.dishCode(
                        SiteType.FAPFOLDER, "${folder.trim('/')}/${post.postId}"
                    ),
                )
            }

            SiteType.BUONDUA -> {
                val repo = com.yenaly.han1meviewer.SitesHub.Buondua.data.remote.BuonduaRepo.instance()
                val album = repo.album(code, 1).getOrThrow()
                val videos = repo.allVideos(code, album)
                if (videos.isEmpty()) noVideo()
                videos.flatMap { entry ->
                    video(
                        entry.url, "default", entry.title, item.coverUrl,
                        dishCode = SiteCheckIn.dishCode(
                            SiteType.BUONDUA,
                            com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaDownloads
                                .videoCodeFor(code, entry),
                        ),
                    )
                }
            }

            SiteType.REDGIFS -> throw IOException(context.getString(R.string.pl_dl_unsupported))
        }
    }

    private suspend fun resolveHentaiMama(context: Context, item: Item): Pair<String, String> {
        val network = hentaiMamaNetwork.get()
        val repo = com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetworkRepo.instance()
        val settings = com.yenaly.han1meviewer.SitesHub.HentaiMama.settings.HentaiMamaVideoSettings
        val url = item.webUrl?.takeIf { it.contains("episode", ignoreCase = true) }
            ?: "${network.baseUrl.trimEnd('/')}/episodes/${item.code}/"
        val page = repo.getVideoDetail(url)
            .first { it !is VideoLoadingState.Loading }
            .require(context)
            .page ?: throw IOException(context.getString(R.string.pl_dl_no_video))
        val preferred = settings.preferredQuality
        val byQuality = page.player.mp4UrlByQuality
        if (byQuality.isNotEmpty()) {
            val key = byQuality.keys.firstOrNull { it.equals(preferred, ignoreCase = true) }
                ?: byQuality.keys.first()
            return byQuality.getValue(key) to key
        }
        page.player.mp4Url?.takeIf { it.isNotBlank() }?.let { return it to "Default" }
        val mirrors = page.player.mirrors
        val server = settings.preferredServer
        val index = if (server == settings.SERVER_AUTO) {
            mirrors.indexOfFirst { it.isActive }.coerceAtLeast(0)
        } else {
            mirrors.indexOfFirst { it.label.contains(server, ignoreCase = true) }.coerceAtLeast(0)
        }
        val option = mirrors.getOrNull(index)?.optionId?.removePrefix("option-")?.toIntOrNull()
            ?: (index + 1)
        val links = withContext(Dispatchers.IO) {
            val body = network.service.getVideoDetail(url).body()?.string().orEmpty()
            repo.extractVideoLinks(body, option)
        }
        val link = links.firstOrNull { it.quality.equals(preferred, ignoreCase = true) }
            ?: links.firstOrNull()
            ?: throw IOException(context.getString(R.string.pl_dl_no_video))
        return link.url to link.quality
    }

    companion object {
        private const val TAG = "PlaylistDownloader"
        private const val RESOLVE_TIMEOUT = 60_000L

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): PlaylistDownloader = SiteObjectsEntryPoint.get(applicationContext).playlistDownloader()
    }
}
