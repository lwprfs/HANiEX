package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.repository

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlDatabase
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlHistoryDao
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object BlinkgirlHistoryRepo {

    @Volatile private var isInitialized = false
    @Volatile private lateinit var appContext: Context

    private val writeMutex = Mutex()

    fun init(context: Context) {
        if (isInitialized) return
        synchronized(this) {
            if (isInitialized) return
            appContext = context.applicationContext
            isInitialized = true
        }
    }

    private val dao: BlinkgirlHistoryDao by lazy {
        check(isInitialized) { "BlinkgirlHistoryRepo not initialized" }
        BlinkgirlDatabase.getInstance(appContext).blinkgirlHistoryDao()
    }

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
}
