package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CosplayboobsHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<CosplayboobsHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: CosplayboobsHistoryEntity)

    @Query("SELECT * FROM cosplayboobs_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<CosplayboobsHistoryEntity>>

    @Query("SELECT * FROM cosplayboobs_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<CosplayboobsHistoryEntity>

    @Query("SELECT * FROM cosplayboobs_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<CosplayboobsHistoryEntity>

    @Query("SELECT COUNT(*) FROM cosplayboobs_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM cosplayboobs_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM cosplayboobs_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM cosplayboobs_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): CosplayboobsHistoryEntity?
}
