package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StrawberryFieldsHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<StrawberryFieldsHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: StrawberryFieldsHistoryEntity)

    @Query("SELECT * FROM strawberryfields_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<StrawberryFieldsHistoryEntity>>

    @Query("SELECT * FROM strawberryfields_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<StrawberryFieldsHistoryEntity>

    @Query("SELECT * FROM strawberryfields_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<StrawberryFieldsHistoryEntity>

    @Query("SELECT COUNT(*) FROM strawberryfields_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM strawberryfields_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM strawberryfields_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM strawberryfields_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): StrawberryFieldsHistoryEntity?
}
