package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteRepoEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class HentaiMamaHistoryRepo @Inject constructor(
    private val dao: HentaiMamaHistoryDao,
) {



    private val writeMutex = Mutex()



    fun loadAll(): Flow<List<HentaiMamaHistoryEntity>> = dao.loadAll()

    suspend fun getAll(): List<HentaiMamaHistoryEntity> = withContext(Dispatchers.IO) {
        runCatching { dao.getAll() }.getOrDefault(emptyList())
    }

    suspend fun getPage(limit: Int, offset: Int): List<HentaiMamaHistoryEntity> =
        withContext(Dispatchers.IO) { dao.getPage(limit, offset) }

    suspend fun getTotalCount(): Int = withContext(Dispatchers.IO) { dao.getTotalCount() }

    suspend fun getByVideoCode(videoCode: String): HentaiMamaHistoryEntity? =
        withContext(Dispatchers.IO) {
            runCatching { dao.getByVideoCode(videoCode) }.getOrNull()
        }

    suspend fun deleteByVideoCode(videoCode: String) = withContext(Dispatchers.IO) {
        dao.deleteByVideoCode(videoCode)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) { dao.deleteAll() }

    suspend fun saveProgress(
        videoCode: String,
        title: String,
        coverUrl: String,
        episodeUrl: String,
        episodeNumber: Float,
        episodeTitle: String,
        position: Long,
        duration: Long,
        isPlaying: Boolean,
        completed: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val existing = dao.getByVideoCode(videoCode)
            val now = System.currentTimeMillis()

            val entity = if (existing != null) {

                val rawDelta = position - existing.lastPosition
                val creditedDelta =
                    if (isPlaying && rawDelta in 0L..MAX_SANE_DELTA_MS) rawDelta else 0L

                val episodeChanged =
                    episodeUrl.isNotBlank() &&
                            existing.lastEpisodeUrl.isNotBlank() &&
                            existing.lastEpisodeUrl != episodeUrl

                val completedFlag =
                    completed || (duration > 0 && position >= duration - COMPLETE_GRACE_MS)

                val watchCountBump =
                    episodeChanged ||
                            (existing.completed.not() && completedFlag)

                existing.copy(
                    title = title.ifBlank { existing.title },
                    coverUrl = coverUrl.ifBlank { existing.coverUrl },
                    lastEpisodeUrl = episodeUrl.ifBlank { existing.lastEpisodeUrl },
                    lastEpisodeNumber = if (episodeNumber > 0f) episodeNumber
                    else existing.lastEpisodeNumber,
                    lastEpisodeTitle = episodeTitle.ifBlank { existing.lastEpisodeTitle },
                    lastPosition = if (episodeChanged) position else position,
                    totalDuration = if (duration > 0) duration else existing.totalDuration,
                    watchDate = now,
                    watchDuration = existing.watchDuration + creditedDelta,
                    watchCount = existing.watchCount + if (watchCountBump) 1 else 0,
                    completed = completedFlag,
                )
            } else {
                HentaiMamaHistoryEntity(
                    videoCode = videoCode,
                    title = title,
                    coverUrl = coverUrl,
                    lastEpisodeUrl = episodeUrl,
                    lastEpisodeNumber = episodeNumber,
                    lastEpisodeTitle = episodeTitle,
                    lastPosition = position,
                    totalDuration = duration,
                    watchDate = now,
                    watchDuration = 0L,
                    watchCount = 1,
                    completed = completed,
                )
            }
            dao.insertOrUpdate(entity)
        }
    }

    suspend fun markStartedOver(videoCode: String) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val existing = dao.getByVideoCode(videoCode) ?: return@withLock
            dao.insertOrUpdate(
                existing.copy(
                    lastPosition = 0L,
                    completed = false,
                    watchDate = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun shouldOfferResume(videoCode: String): Boolean = withContext(Dispatchers.IO) {
        val existing = dao.getByVideoCode(videoCode) ?: return@withContext false
        !existing.completed && existing.lastPosition > MIN_RESUME_THRESHOLD_MS
    }

    companion object {
        private const val MAX_SANE_DELTA_MS = 10_000L
        private const val COMPLETE_GRACE_MS = 3_000L
        private const val MIN_RESUME_THRESHOLD_MS = 5_000L
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): HentaiMamaHistoryRepo = SiteRepoEntryPoint.get(applicationContext).hentaiMamaHistoryRepo()
    }
}
