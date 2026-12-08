package com.yenaly.han1meviewer.logic

import com.yenaly.han1meviewer.di.ServicesEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import javax.inject.Inject
import javax.inject.Singleton
import android.content.Context
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.dao.CheckInRecordDatabase
import com.yenaly.han1meviewer.logic.dao.HistoryDatabase
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.logic.entity.SideDishEntity
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderDatabase
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaDatabase
import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvDatabase
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirDatabase
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryDatabase
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlDatabase
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaDatabase
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class SiteCheckIn @Inject constructor(
    private val blinkgirlDatabase: Lazy<BlinkgirlDatabase>,
    private val buonduaDatabase: Lazy<BuonduaDatabase>,
    private val fapFolderDatabase: Lazy<FapFolderDatabase>,
    private val hentaiMamaDatabase: Lazy<HentaiMamaDatabase>,
    private val missAvDatabase: Lazy<MissAvDatabase>,
    private val onAirDatabase: Lazy<OnAirDatabase>,
    private val strawberryDatabase: Lazy<StrawberryDatabase>,
    private val checkInRecordDatabase: Lazy<CheckInRecordDatabase>,
    private val historyDatabase: Lazy<HistoryDatabase>,
) {

    suspend fun todayCount(context: Context): Int {
        return checkInRecordDatabase.get().checkInDao()
            .getCountByDate(LocalDate.now().toString())
    }

    suspend fun quickCheckIn(
        context: Context,
        site: SiteType,
        videoCode: String,
        title: String,
        coverUrl: String?,
        feeling: String,
    ) {
        val db = checkInRecordDatabase.get()
        val code = dishCode(site, videoCode)
        val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val record = CheckInRecordEntity(
            date = LocalDate.now().toString(),
            time = time,
            type = CheckInType.MASTURBATION.storeName,
            sideDishes = "$title$SEP$code",
            feeling = feeling,
        )
        db.checkInDao().insert(record)
        if (!coverUrl.isNullOrBlank()) {
            db.sideDishDao().insertAll(
                listOf(SideDishEntity(videoCode = code, title = title, coverUrl = coverUrl))
            )
        }
    }

    suspend fun recentWatchedAllSites(context: Context, limit: Int): List<WatchHistoryEntity> {
        val result = mutableListOf<WatchHistoryEntity>()
        ignoreErrors {
            result += historyDatabase.get().watchHistory.getRecentWatches(limit)
        }
        ignoreErrors {
            missAvDatabase.get().missAvHistoryDao().getPage(limit, 0).forEach {
                result += WatchHistoryEntity(
                    coverUrl = it.coverUrl,
                    title = it.title,
                    releaseDate = 0L,
                    watchDate = it.watchDate,
                    videoCode = dishCode(SiteType.MISSAV, it.videoCode),
                )
            }
        }
        ignoreErrors {
            hentaiMamaDatabase.get().historyDao().getPage(limit, 0).forEach {
                result += WatchHistoryEntity(
                    coverUrl = it.coverUrl,
                    title = if (it.lastEpisodeTitle.isBlank()) it.title
                    else "${it.title} - ${it.lastEpisodeTitle}",
                    releaseDate = 0L,
                    watchDate = it.watchDate,
                    videoCode = dishCode(SiteType.HENTAIMAMA, it.videoCode),
                )
            }
        }
        ignoreErrors {
            onAirDatabase.get().onAirHistoryDao().getPage(limit, 0).forEach {
                result += WatchHistoryEntity(
                    coverUrl = it.coverUrl,
                    title = it.title,
                    releaseDate = 0L,
                    watchDate = it.watchDate,
                    videoCode = dishCode(SiteType.ONAIR, it.videoId),
                )
            }
        }
        ignoreErrors {
            strawberryDatabase.get().strawberryHistoryDao().getPage(limit, 0).forEach {
                result += WatchHistoryEntity(
                    coverUrl = it.coverUrl,
                    title = it.title,
                    releaseDate = 0L,
                    watchDate = it.watchDate,
                    videoCode = dishCode(SiteType.STRAWBERRY, it.videoId),
                )
            }
        }
        ignoreErrors {
            fapFolderDatabase.get().fapFolderHistoryDao().getPage(limit, 0)
                .forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.FAPFOLDER, it.postId.toString()),
                    )
                }
        }
        ignoreErrors {
            buonduaDatabase.get()
                .buonduaHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.BUONDUA, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            blinkgirlDatabase.get()
                .blinkgirlHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.BLINKGIRL, it.videoCode),
                    )
                }
        }
        com.yenaly.han1meviewer.sites.SiteRegistry.historySites().forEach { registrySite ->
            ignoreErrors {
                com.yenaly.han1meviewer.sites.SiteRegistry.history(registrySite)?.recent(limit)?.forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(registrySite, it.videoCode),
                    )
                }
            }
        }
        return result.sortedByDescending { it.watchDate }.take(limit)
    }

    suspend fun rememberCover(context: Context, dishCode: String, title: String, coverUrl: String) {
        if (coverUrl.isBlank()) return
        checkInRecordDatabase.get().sideDishDao()
            .insertAll(listOf(SideDishEntity(dishCode, title, coverUrl)))
    }

    /**
     * Legacy static access for code that cannot be constructor-injected yet. All state lives in the
     * Hilt singleton; remove once callers inject [SiteCheckIn] directly.
     */
    companion object {
        const val SEP = "\u001E"

        fun get(): SiteCheckIn = ServicesEntryPoint.get(applicationContext).siteCheckIn()


        private fun prefixOf(site: SiteType): String? = when (site) {
            SiteType.HANIME, SiteType.JAVCHU -> null
            SiteType.MISSAV -> "missav"
            SiteType.HENTAIMAMA -> "hentaimama"
            SiteType.ONAIR -> "onair"
            SiteType.STRAWBERRY -> "strawberry"
            SiteType.FAPFOLDER -> "fapfolder"
            SiteType.BUONDUA -> "buondua"
            SiteType.BLINKGIRL -> "blinkgirl"
            SiteType.REDGIFS -> "redgifs"
            else -> com.yenaly.han1meviewer.sites.SiteRegistry.checkInKey(site)
        }

        fun dishCode(site: SiteType, code: String): String {
            val prefix = prefixOf(site) ?: return code
            return "$prefix:$code"
        }

        fun siteOfDishCode(dishCode: String): SiteType? {
            val prefix = dishCode.substringBefore(":", "")
            if (prefix.isEmpty() || prefix == dishCode) return null
            return when (prefix) {
                "missav" -> SiteType.MISSAV
                "hentaimama" -> SiteType.HENTAIMAMA
                "onair" -> SiteType.ONAIR
                "strawberry" -> SiteType.STRAWBERRY
                "fapfolder" -> SiteType.FAPFOLDER
                "buondua" -> SiteType.BUONDUA
                "blinkgirl" -> SiteType.BLINKGIRL
                "redgifs" -> SiteType.REDGIFS
                else -> com.yenaly.han1meviewer.sites.SiteRegistry.siteForCheckInKey(prefix)
            }
        }

        fun rawCodeOfDishCode(dishCode: String): String =
            if (siteOfDishCode(dishCode) != null) dishCode.substringAfter(":") else dishCode

        suspend fun todayCount(context: Context): Int = get().todayCount(context)

        suspend fun quickCheckIn(
            context: Context,
            site: SiteType,
            videoCode: String,
            title: String,
            coverUrl: String?,
            feeling: String,
        ) = get().quickCheckIn(context, site, videoCode, title, coverUrl, feeling)

        suspend fun recentWatchedAllSites(context: Context, limit: Int): List<WatchHistoryEntity> = get().recentWatchedAllSites(context, limit)

        suspend fun rememberCover(context: Context, dishCode: String, title: String, coverUrl: String) = get().rememberCover(context, dishCode, title, coverUrl)
    }
}
