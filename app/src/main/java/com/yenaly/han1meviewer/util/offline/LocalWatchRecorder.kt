package com.yenaly.han1meviewer.util.offline


import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryHistoryRepo
import dagger.Lazy
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.util.Log
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Coomer.data.repository.CoomerHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Coser.data.repository.CoserHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.repository.CosplayteleHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.repository.CosplayboobsHistoryRepo
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.repository.StrawberryFieldsHistoryRepo
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderHistoryRepo
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.repository.FuckingSessionHistoryRepo
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.repository.HornySimpHistoryRepo
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.repository.FullVideosHistoryRepo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaHistoryRepo
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.repository.LeakGalleryHistoryRepo
import com.yenaly.han1meviewer.SitesHub.MissAV.data.repository.MissAvHistoryRepo
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirHistoryRepo
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.repository.RouVideoHistoryRepo
import com.yenaly.han1meviewer.SitesHub.SupJav.data.repository.SupJavHistoryRepo
import com.yenaly.han1meviewer.SitesHub.JavMost.data.repository.JavMostHistoryRepo
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.repository.PerverZijaHistoryRepo
import com.yenaly.han1meviewer.SitesHub.JavDock.data.repository.JavDockHistoryRepo
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.repository.JavGuruHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.repository.WumaobiHistoryRepo
import com.yenaly.han1meviewer.SitesHub.XHamster.data.repository.XHamsterHistoryRepo
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.repository.XXXTubeHistoryRepo
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.repository.CosplayPornTubeHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.repository.ThotvidHistoryRepo
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.util.application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class LocalWatchRecorder @Inject constructor(
    private val onAirHistory: Lazy<OnAirHistoryRepo>,
    private val strawberryHistory: Lazy<StrawberryHistoryRepo>,
    private val fapFolderHistory: Lazy<FapFolderHistoryRepo>,
    private val hentaiMamaHistory: Lazy<HentaiMamaHistoryRepo>,
    private val missAvHistory: Lazy<MissAvHistoryRepo>,
    private val supJavHistory: Lazy<SupJavHistoryRepo>,
    private val rouVideoHistory: Lazy<RouVideoHistoryRepo>,
    private val xHamsterHistory: Lazy<XHamsterHistoryRepo>,
    private val cosplayteleHistory: Lazy<CosplayteleHistoryRepo>,
    private val cosplayboobsHistory: Lazy<CosplayboobsHistoryRepo>,
    private val strawberryFieldsHistory: Lazy<StrawberryFieldsHistoryRepo>,
    private val coserHistory: Lazy<CoserHistoryRepo>,
    private val fullVideosHistory: Lazy<FullVideosHistoryRepo>,
    private val fuckingSessionHistory: Lazy<FuckingSessionHistoryRepo>,
    private val hornySimpHistory: Lazy<HornySimpHistoryRepo>,
    private val wumaobiHistory: Lazy<WumaobiHistoryRepo>,
    private val xXXTubeHistory: Lazy<XXXTubeHistoryRepo>,
    private val cosplayPornTubeHistory: Lazy<CosplayPornTubeHistoryRepo>,
    private val thotvidHistory: Lazy<ThotvidHistoryRepo>,
    private val javMostHistory: Lazy<JavMostHistoryRepo>,
    private val perverZijaHistory: Lazy<PerverZijaHistoryRepo>,
    private val javDockHistory: Lazy<JavDockHistoryRepo>,
    private val javGuruHistory: Lazy<JavGuruHistoryRepo>,
    private val coomerHistory: Lazy<CoomerHistoryRepo>,
    private val leakGalleryHistory: Lazy<LeakGalleryHistoryRepo>,
    private val localWatchStore: Lazy<LocalWatchStore>,
) {


    suspend fun record(
        dishCode: String,
        title: String,
        coverUrl: String,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (dishCode.isBlank() || dishCode == "-1") return@withContext
        if (positionMs <= 0L && durationMs <= 0L) return@withContext

        val completed = durationMs > 0 && positionMs >= durationMs - COMPLETE_GRACE_MS
        val entry = LocalWatchEntry(
            code = dishCode,
            title = title,
            coverUrl = coverUrl,
            positionMs = positionMs,
            durationMs = durationMs,
            watchedAt = System.currentTimeMillis(),
            completed = completed,
        )
        localWatchStore.get().record(entry)
        val saved = localWatchStore.get().get(dishCode) ?: entry
        runCatching { writeSiteHistory(saved, isPlaying) }
            .onFailure { Log.w(TAG, "site history write failed for $dishCode", it) }
    }

    private suspend fun writeSiteHistory(e: LocalWatchEntry, isPlaying: Boolean) {
        val raw = e.rawCode
        val pos = e.positionMs
        val total = e.durationMs
        val done = e.completed
        when (e.site) {
            SiteType.HANIME, SiteType.JAVCHU -> {
                val existing = DatabaseRepo.WatchHistory.findBy(e.code)
                val now = System.currentTimeMillis()
                DatabaseRepo.WatchHistory.insert(
                    WatchHistoryEntity(
                        coverUrl = e.coverUrl.ifBlank { existing?.coverUrl.orEmpty() },
                        title = e.title.ifBlank { existing?.title.orEmpty() },
                        releaseDate = existing?.releaseDate ?: now,
                        watchDate = now,
                        videoCode = e.code,
                        progress = pos,
                        watched = done || existing?.watched == true,
                    )
                )
                DatabaseRepo.WatchHistory.updateProgress(e.code, pos)
                if (done) DatabaseRepo.WatchHistory.markWatched(e.code)
            }

            SiteType.ONAIR -> {
                onAirHistory.get().saveProgress(
                    videoId = raw, title = e.title, coverUrl = e.coverUrl, uploaderName = null,
                    position = pos, duration = total, isPlaying = isPlaying,
                )
            }

            SiteType.STRAWBERRY -> {
                strawberryHistory.get().saveProgress(
                    videoId = raw, title = e.title, coverUrl = e.coverUrl, uploaderName = null,
                    position = pos, duration = total, isPlaying = isPlaying,
                )
            }

            SiteType.FAPFOLDER -> {
                val postId = raw.toLongOrNull() ?: return
                fapFolderHistory.get().saveProgress(
                    postId = postId, title = e.title, coverUrl = e.coverUrl, isVideo = true,
                    positionMs = pos, durationMs = total, isPlaying = isPlaying, completed = done,
                )
            }

            SiteType.HENTAIMAMA -> {
                hentaiMamaHistory.get().saveProgress(
                    videoCode = raw, title = e.title, coverUrl = e.coverUrl,
                    episodeUrl = "", episodeNumber = 0f, episodeTitle = "",
                    position = pos, duration = total, isPlaying = isPlaying, completed = done,
                )
            }

            SiteType.MISSAV -> {
                missAvHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.SUPJAV -> {
                supJavHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.ROUVIDEO -> {
                rouVideoHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.XHAMSTER -> {
                xHamsterHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.COSPLAYTELE -> {
                cosplayteleHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }
            SiteType.COSPLAYBOOBS -> {
                cosplayboobsHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }
            SiteType.STRAWBERRYFIELDS -> {
                strawberryFieldsHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.COSER -> {
                coserHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.FULLVIDEOS -> {
                fullVideosHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.FUCKINGSESSION -> {
                fuckingSessionHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }
            SiteType.HORNYSIMP -> {
                hornySimpHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.WUMAOBI -> {
                wumaobiHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.XXXTUBE -> {
                xXXTubeHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.COSPLAYPORNTUBE -> {
                cosplayPornTubeHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.THOTVID -> {
                thotvidHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.JAVMOST -> {
                javMostHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.PERVERZIJA -> {
                perverZijaHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.JAVDOCK -> {
                javDockHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.JAVGURU -> {
                javGuruHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.COOMER -> {
                coomerHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.LEAKGALLERY -> {
                leakGalleryHistory.get().upsertWatchProgress(raw, e.title, e.coverUrl, pos, total, isPlaying, done)
            }

            SiteType.BUONDUA, SiteType.BLINKGIRL, SiteType.REDGIFS -> Unit
        }
    }

    companion object {
    private const val TAG = "LocalWatchRecorder"
    private const val COMPLETE_GRACE_MS = 3_000L
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): LocalWatchRecorder = SiteObjectsEntryPoint.get(applicationContext).localWatchRecorder()
    }
}
