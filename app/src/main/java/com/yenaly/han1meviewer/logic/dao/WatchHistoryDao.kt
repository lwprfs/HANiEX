package com.yenaly.han1meviewer.logic.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WatchHistoryDao {

    @Query("SELECT * FROM WatchHistoryEntity ORDER BY watchDate DESC")
    abstract fun loadAll(): Flow<MutableList<WatchHistoryEntity>>

    @Query("SELECT * FROM WatchHistoryEntity ORDER BY watchDate DESC")
    abstract suspend fun getAll(): List<WatchHistoryEntity>

    @Delete
    abstract suspend fun delete(history: WatchHistoryEntity)

    @Query("DELETE FROM WatchHistoryEntity")
    abstract suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(history: WatchHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(histories: List<WatchHistoryEntity>)

    @Update(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun update(history: WatchHistoryEntity)

    @Query("SELECT * FROM WatchHistoryEntity WHERE (`videoCode` = :videoCode) LIMIT 1")
    abstract suspend fun findBy(videoCode: String): WatchHistoryEntity?

    @Query("SELECT * FROM WatchHistoryEntity WHERE videoCode IN (:videoCodes)")
    abstract suspend fun findByVideoCodes(videoCodes: List<String>): List<WatchHistoryEntity>

    @Query("SELECT videoCode FROM WatchHistoryEntity WHERE videoCode IN (:codes) AND watched = 1")
    abstract suspend fun getWatchedCodes(codes: List<String>): List<String>

    @Query("UPDATE WatchHistoryEntity SET watched = 1 WHERE videoCode = :videoCode")
    abstract suspend fun markWatched(videoCode: String)

    @Query("SELECT * FROM WatchHistoryEntity ORDER BY watchDate DESC LIMIT :limit")
    abstract suspend fun getRecentWatches(limit: Int): List<WatchHistoryEntity>

    @Query("UPDATE WatchHistoryEntity SET progress = :progress WHERE videoCode = :videoCode")
    abstract suspend fun updateProgress(videoCode: String, progress: Long)

    @Query("UPDATE WatchHistoryEntity SET coverUrl = :coverUrl WHERE videoCode = :videoCode")
    abstract suspend fun updateCoverUrl(videoCode: String, coverUrl: String): Int

    private val watchSessionGapMs = 10 * 60 * 1000L

    @Transaction
    open suspend fun insertOrUpdate(history: WatchHistoryEntity) {
        val dbEntity = findBy(history.videoCode)
        if (dbEntity != null) {
            val sameSession = history.watchDate - dbEntity.watchDate in 0..watchSessionGapMs
            val merged = history.copy(
                id = dbEntity.id,
                progress = if (history.progress == 0L) dbEntity.progress else history.progress,
                watched = dbEntity.watched || history.watched,
                watchCount = if (sameSession) dbEntity.watchCount else dbEntity.watchCount + 1,
                firstWatchDate = dbEntity.firstWatchDate ?: dbEntity.watchDate,
                tags = history.tags ?: dbEntity.tags,
                genre = history.genre ?: dbEntity.genre,
                artist = history.artist ?: dbEntity.artist,
                durationMs = history.durationMs ?: dbEntity.durationMs,
            )
            update(merged)
        } else {
            insert(history.copy(watchCount = 1, firstWatchDate = history.watchDate))
        }
    }
}
