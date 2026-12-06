package com.yenaly.han1meviewer.SitesHub.JavGuru.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JavGuruHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<JavGuruHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: JavGuruHistoryEntity)

    @Query("SELECT * FROM javguru_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<JavGuruHistoryEntity>>

    @Query("SELECT * FROM javguru_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<JavGuruHistoryEntity>

    @Query("SELECT * FROM javguru_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<JavGuruHistoryEntity>

    @Query("SELECT COUNT(*) FROM javguru_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM javguru_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM javguru_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM javguru_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): JavGuruHistoryEntity?
}
