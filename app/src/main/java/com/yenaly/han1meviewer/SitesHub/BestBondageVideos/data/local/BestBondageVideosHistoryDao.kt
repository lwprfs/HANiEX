package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BestBondageVideosHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<BestBondageVideosHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: BestBondageVideosHistoryEntity)

    @Query("SELECT * FROM bestbondagevideos_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<BestBondageVideosHistoryEntity>>

    @Query("SELECT * FROM bestbondagevideos_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<BestBondageVideosHistoryEntity>

    @Query("SELECT * FROM bestbondagevideos_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<BestBondageVideosHistoryEntity>

    @Query("SELECT COUNT(*) FROM bestbondagevideos_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM bestbondagevideos_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM bestbondagevideos_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM bestbondagevideos_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): BestBondageVideosHistoryEntity?
}
