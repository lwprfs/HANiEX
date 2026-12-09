package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CandidShinyHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<CandidShinyHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: CandidShinyHistoryEntity)

    @Query("SELECT * FROM candidshiny_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<CandidShinyHistoryEntity>>

    @Query("SELECT * FROM candidshiny_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<CandidShinyHistoryEntity>

    @Query("SELECT * FROM candidshiny_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<CandidShinyHistoryEntity>

    @Query("SELECT COUNT(*) FROM candidshiny_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM candidshiny_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM candidshiny_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM candidshiny_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): CandidShinyHistoryEntity?
}
