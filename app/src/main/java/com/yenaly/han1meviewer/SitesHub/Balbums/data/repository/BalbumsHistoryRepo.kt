package com.yenaly.han1meviewer.SitesHub.Balbums.data.repository

import javax.inject.Inject
import javax.inject.Singleton

import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsDatabase
import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsHistoryDao
import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class BalbumsHistoryRepo @Inject constructor(
    private val dao: BalbumsHistoryDao,
) {


    private val writeMutex = Mutex()



    fun loadAll(): Flow<List<BalbumsHistoryEntity>> = dao.loadAll()

    suspend fun deleteAll() {
        withContext(Dispatchers.IO) { dao.deleteAll() }
    }

    suspend fun deleteByVideoCode(videoCode: String) {
        withContext(Dispatchers.IO) { dao.deleteByVideoCode(videoCode) }
    }

    suspend fun getByVideoCode(videoCode: String): BalbumsHistoryEntity? =
        withContext(Dispatchers.IO) { runCatching { dao.getByVideoCode(videoCode) }.getOrNull() }

    suspend fun recordVisit(code: String, title: String, coverUrl: String, page: Int) =
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val existing = dao.getByVideoCode(code)
                val now = System.currentTimeMillis()
                dao.insertOrUpdate(
                    existing?.copy(
                        title = title,
                        coverUrl = coverUrl.ifBlank { existing.coverUrl },
                        watchDate = now,
                        lastPage = maxOf(existing.lastPage, page),
                        watchCount = existing.watchCount + 1,
                    ) ?: BalbumsHistoryEntity(
                        videoCode = code, title = title, coverUrl = coverUrl,
                        watchDate = now, lastPage = page, watchCount = 1,
                    )
                )
            }
        }

}
