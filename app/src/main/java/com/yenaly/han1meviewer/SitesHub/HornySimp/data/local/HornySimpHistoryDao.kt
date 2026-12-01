package com.yenaly.han1meviewer.SitesHub.HornySimp.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HornySimpHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<HornySimpHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: HornySimpHistoryEntity)

    @Query("SELECT * FROM hornysimp_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<HornySimpHistoryEntity>>

    @Query("SELECT * FROM hornysimp_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<HornySimpHistoryEntity>

    @Query("SELECT * FROM hornysimp_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<HornySimpHistoryEntity>

    @Query("SELECT COUNT(*) FROM hornysimp_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM hornysimp_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM hornysimp_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM hornysimp_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): HornySimpHistoryEntity?
}
