package com.yenaly.han1meviewer.SitesHub.Thotvid.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ThotvidHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<ThotvidHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: ThotvidHistoryEntity)

    @Query("SELECT * FROM thotvid_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<ThotvidHistoryEntity>>

    @Query("SELECT * FROM thotvid_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<ThotvidHistoryEntity>

    @Query("SELECT * FROM thotvid_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<ThotvidHistoryEntity>

    @Query("SELECT COUNT(*) FROM thotvid_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM thotvid_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM thotvid_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM thotvid_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): ThotvidHistoryEntity?
}
