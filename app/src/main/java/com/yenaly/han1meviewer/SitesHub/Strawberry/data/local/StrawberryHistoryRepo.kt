package com.yenaly.han1meviewer.SitesHub.Strawberry.data.local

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
class StrawberryHistoryRepo @Inject constructor(
    private val dao: StrawberryHistoryDao,
) {



    private val writeMutex = Mutex()



    fun loadAll(): Flow<List<StrawberryHistoryEntity>> = dao.loadAll()

    suspend fun getAll(): List<StrawberryHistoryEntity> = withContext(Dispatchers.IO) {
        runCatching { dao.getAll() }.getOrDefault(emptyList())
    }

    suspend fun getPage(limit: Int, offset: Int): List<StrawberryHistoryEntity> =
        withContext(Dispatchers.IO) { dao.getPage(limit, offset) }

    suspend fun getTotalCount(): Int = withContext(Dispatchers.IO) { dao.getTotalCount() }

    suspend fun getByVideoId(videoId: String): StrawberryHistoryEntity? =
        withContext(Dispatchers.IO) {
            runCatching { dao.getByVideoId(videoId) }.getOrNull()
        }

    suspend fun deleteByVideoId(videoId: String) = withContext(Dispatchers.IO) {
        dao.deleteByVideoId(videoId)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) { dao.deleteAll() }

    suspend fun saveProgress(
        videoId: String,
        title: String,
        coverUrl: String,
        uploaderName: String?,
        position: Long,
        duration: Long,
        isPlaying: Boolean,
        quality: String? = null,
    ) = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext
        writeMutex.withLock {
            val existing = dao.getByVideoId(videoId)
            val now = System.currentTimeMillis()

            val entity = if (existing != null) {
                val rawDelta = position - existing.lastPosition
                val creditedDelta =
                    if (isPlaying && rawDelta in 0L..MAX_SANE_DELTA_MS) rawDelta else 0L

                val completedFlag =
                    duration > 0 && position >= duration - COMPLETE_GRACE_MS

                val watchCountBump =
                    existing.completed.not() && completedFlag

                existing.copy(
                    title = title.ifBlank { existing.title },
                    coverUrl = coverUrl.ifBlank { existing.coverUrl },
                    uploaderName = uploaderName ?: existing.uploaderName,
                    lastPosition = position,
                    totalDuration = if (duration > 0) duration else existing.totalDuration,
                    watchDate = now,
                    watchDuration = existing.watchDuration + creditedDelta,
                    watchCount = existing.watchCount + if (watchCountBump) 1 else 0,
                    completed = completedFlag,
                    lastQuality = quality ?: existing.lastQuality,
                )
            } else {
                StrawberryHistoryEntity(
                    videoId = videoId,
                    title = title,
                    coverUrl = coverUrl,
                    uploaderName = uploaderName,
                    lastPosition = position,
                    totalDuration = duration,
                    watchDate = now,
                    watchDuration = 0L,
                    watchCount = 1,
                    completed = duration > 0 && position >= duration - COMPLETE_GRACE_MS,
                    lastQuality = quality,
                )
            }
            dao.insertOrUpdate(entity)
        }
    }

    suspend fun markStartedOver(videoId: String) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val existing = dao.getByVideoId(videoId) ?: return@withLock
            dao.insertOrUpdate(
                existing.copy(
                    lastPosition = 0L,
                    completed = false,
                    watchDate = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun shouldOfferResume(videoId: String): Boolean = withContext(Dispatchers.IO) {
        val existing = dao.getByVideoId(videoId) ?: return@withContext false
        !existing.completed && existing.lastPosition > MIN_RESUME_THRESHOLD_MS
    }

    companion object {
        private const val MAX_SANE_DELTA_MS = 10_000L
        private const val COMPLETE_GRACE_MS = 3_000L
        private const val MIN_RESUME_THRESHOLD_MS = 5_000L
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): StrawberryHistoryRepo = SiteRepoEntryPoint.get(applicationContext).strawberryHistoryRepo()
    }
}
