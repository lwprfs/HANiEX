package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.SeriesCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import dagger.Lazy

@Singleton
class HentaiMamaSeriesRepo @Inject constructor(
    private val seriesDao: Lazy<HentaiMamaSeriesDao>,
) {

    private val writeMutex = Mutex()

    private val dao: HentaiMamaSeriesDao get() = seriesDao.get()

    fun loadAll(): Flow<List<HentaiMamaSeriesEntity>> = dao.loadAll()

    suspend fun getBySlug(slug: String): HentaiMamaSeriesEntity? =
        withContext(Dispatchers.IO) {
            runCatching { dao.getBySlug(slug) }.getOrNull()
        }

    suspend fun getBySource(source: String): List<HentaiMamaSeriesEntity> =
        withContext(Dispatchers.IO) {
            runCatching { dao.getBySource(source) }.getOrDefault(emptyList())
        }

    suspend fun upsert(card: SeriesCard, source: String) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            dao.upsert(card.toEntity(source))
        }
    }

    suspend fun upsertAll(cards: List<SeriesCard>, source: String) =
        withContext(Dispatchers.IO) {
            if (cards.isEmpty()) return@withContext
            writeMutex.withLock {
                dao.upsertAll(cards.map { it.toEntity(source) })
            }
        }

    suspend fun deleteBySlug(slug: String) = withContext(Dispatchers.IO) {
        dao.deleteBySlug(slug)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) { dao.deleteAll() }

    private fun SeriesCard.toEntity(source: String): HentaiMamaSeriesEntity =
        HentaiMamaSeriesEntity(
            slug = slug,
            url = url,
            title = title,
            altTitles = altTitles.joinToString("|"),
            thumbSmall = thumbSmall,
            thumbFull = thumbFull,
            posterAlt = posterAlt,
            rating = rating,
            favorites = favorites,
            postId = postId,
            nonce = nonce,
            studios = studios.joinToString("|"),
            studioUrls = studioUrls.joinToString("|"),
            year = year,
            viewsRaw = viewsRaw,
            views = views,
            episodeCount = episodeCount,
            description = description,
            hasLongDescription = hasLongDescription,
            genres = genres.joinToString("|"),
            genreSlugs = genreSlugs.joinToString("|"),
            source = source,
            fetchedAt = System.currentTimeMillis(),
        )

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): HentaiMamaSeriesRepo = SiteObjectsEntryPoint.get(applicationContext).hentaiMamaSeriesRepo()
    }
}
