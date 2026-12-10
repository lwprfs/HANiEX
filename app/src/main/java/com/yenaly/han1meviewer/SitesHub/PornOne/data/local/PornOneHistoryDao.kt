package com.yenaly.han1meviewer.SitesHub.PornOne.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PornOneHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<PornOneHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: PornOneHistoryEntity)

    @Query("SELECT * FROM pornone_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<PornOneHistoryEntity>>

    @Query("SELECT * FROM pornone_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<PornOneHistoryEntity>

    @Query("SELECT * FROM pornone_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<PornOneHistoryEntity>

    @Query("SELECT COUNT(*) FROM pornone_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM pornone_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM pornone_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM pornone_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): PornOneHistoryEntity?
}
