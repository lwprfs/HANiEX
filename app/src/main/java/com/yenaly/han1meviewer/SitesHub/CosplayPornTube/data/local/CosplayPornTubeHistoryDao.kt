package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CosplayPornTubeHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<CosplayPornTubeHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: CosplayPornTubeHistoryEntity)

    @Query("SELECT * FROM cosplayporntube_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<CosplayPornTubeHistoryEntity>>

    @Query("SELECT * FROM cosplayporntube_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<CosplayPornTubeHistoryEntity>

    @Query("SELECT * FROM cosplayporntube_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<CosplayPornTubeHistoryEntity>

    @Query("SELECT COUNT(*) FROM cosplayporntube_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM cosplayporntube_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM cosplayporntube_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM cosplayporntube_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): CosplayPornTubeHistoryEntity?
}
