package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.repository

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteRepoEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlDatabase
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlHistoryDao
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class BlinkgirlHistoryRepo @Inject constructor(
    private val dao: BlinkgirlHistoryDao,
) {


    private val writeMutex = Mutex()



    fun loadAll(): Flow<List<BlinkgirlHistoryEntity>> = dao.loadAll()

    suspend fun deleteAll() {
        withContext(Dispatchers.IO) { dao.deleteAll() }
    }

    suspend fun deleteByVideoCode(videoCode: String) {
        withContext(Dispatchers.IO) { dao.deleteByVideoCode(videoCode) }
    }

    suspend fun getByVideoCode(videoCode: String): BlinkgirlHistoryEntity? =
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
                    ) ?: BlinkgirlHistoryEntity(
                        videoCode = code, title = title, coverUrl = coverUrl,
                        watchDate = now, lastPage = page, watchCount = 1,
                    )
                )
            }
        }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BlinkgirlHistoryRepo = SiteRepoEntryPoint.get(applicationContext).blinkgirlHistoryRepo()
    }
}
