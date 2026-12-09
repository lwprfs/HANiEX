package com.yenaly.han1meviewer.SitesHub.XFetish.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface XFetishHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<XFetishHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: XFetishHistoryEntity)

    @Query("SELECT * FROM xfetish_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<XFetishHistoryEntity>>

    @Query("SELECT * FROM xfetish_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<XFetishHistoryEntity>

    @Query("SELECT * FROM xfetish_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<XFetishHistoryEntity>

    @Query("SELECT COUNT(*) FROM xfetish_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM xfetish_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM xfetish_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM xfetish_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): XFetishHistoryEntity?
}
