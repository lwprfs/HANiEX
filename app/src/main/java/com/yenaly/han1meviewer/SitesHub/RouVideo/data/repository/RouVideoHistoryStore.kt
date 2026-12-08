package com.yenaly.han1meviewer.SitesHub.RouVideo.data.repository

import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoHistoryDao
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoHistoryEntity
import com.yenaly.han1meviewer.sites.SiteHistoryRow
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import dagger.Lazy
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * RouVideo's history as a [SiteHistoryStore]. The repo and DAO are [Lazy] so building the
 * site descriptor at start-up does not touch the Room database.
 */
@Singleton
class RouVideoHistoryStore @Inject constructor(
    private val repo: Lazy<RouVideoHistoryRepo>,
    private val dao: Lazy<RouVideoHistoryDao>,
) : SiteHistoryStore {

    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(RouVideoHistoryEntity.serializer())

    override fun observe(): Flow<List<SiteHistoryRow>> =
        repo.get().loadAll().map { list -> list.map { it.toRow() } }

    override suspend fun recent(limit: Int): List<SiteHistoryRow> =
        withContext(Dispatchers.IO) { dao.get().getPage(limit, 0).map { it.toRow() } }

    override suspend fun delete(videoCode: String) = repo.get().deleteByVideoCode(videoCode)

    override suspend fun deleteAll() = repo.get().deleteAll()

    override suspend fun saveProgress(
        videoCode: String,
        title: String,
        coverUrl: String,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
        completed: Boolean,
    ) {
        repo.get().upsertWatchProgress(
            videoCode, title, coverUrl, positionMs, durationMs, isPlaying, completed,
        )
    }

    /** Same entity list the old typed backup field held, so the data is identical. */
    override suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        json.encodeToString(listSerializer, dao.get().getAllHistorySync())
    }

    override suspend fun importJson(json: String) {
        val list = this.json.decodeFromString(listSerializer, json)
        withContext(Dispatchers.IO) {
            dao.get().deleteAll()
            dao.get().insertAll(list)
        }
    }

    private fun RouVideoHistoryEntity.toRow() = SiteHistoryRow(
        videoCode = videoCode,
        title = title,
        coverUrl = coverUrl,
        watchDate = watchDate,
        lastPosition = lastPosition,
        totalDuration = totalDuration,
    )
}
