package com.yenaly.han1meviewer.SitesHub.Balbums.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BalbumsHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: BalbumsHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<BalbumsHistoryEntity>)

    @Query("SELECT * FROM balbums_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<BalbumsHistoryEntity>

    @Query("SELECT * FROM balbums_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<BalbumsHistoryEntity>>

    @Query("SELECT * FROM balbums_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<BalbumsHistoryEntity>

    @Query("DELETE FROM balbums_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM balbums_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM balbums_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): BalbumsHistoryEntity?
}
