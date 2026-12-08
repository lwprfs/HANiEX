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
import com.yenaly.han1meviewer.SitesHub.Coomer.data.local.CoomerDatabase
import com.yenaly.han1meviewer.SitesHub.Coser.data.local.CoserDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local.CosplayboobsDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local.CosplayteleDatabase
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local.FuckingSessionDatabase
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.local.FullVideosDatabase
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpDatabase
import com.yenaly.han1meviewer.SitesHub.JavDock.data.local.JavDockDatabase
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.local.JavGuruDatabase
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostDatabase
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local.LeakGalleryDatabase
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.local.PerverZijaDatabase
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoDatabase
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsDatabase
import com.yenaly.han1meviewer.SitesHub.SupJav.data.local.SupJavDatabase
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.local.ThotvidDatabase
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local.WumaobiDatabase
import com.yenaly.han1meviewer.SitesHub.XHamster.data.local.XHamsterDatabase
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.local.XXXTubeDatabase
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.local.CosplayPornTubeDatabase
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class SiteCheckIn @Inject constructor(
    private val blinkgirlDatabase: Lazy<BlinkgirlDatabase>,
    private val buonduaDatabase: Lazy<BuonduaDatabase>,
    private val coomerDatabase: Lazy<CoomerDatabase>,
    private val coserDatabase: Lazy<CoserDatabase>,
    private val cosplayboobsDatabase: Lazy<CosplayboobsDatabase>,
    private val cosplayteleDatabase: Lazy<CosplayteleDatabase>,
    private val fapFolderDatabase: Lazy<FapFolderDatabase>,
    private val fuckingSessionDatabase: Lazy<FuckingSessionDatabase>,
    private val fullVideosDatabase: Lazy<FullVideosDatabase>,
    private val hentaiMamaDatabase: Lazy<HentaiMamaDatabase>,
    private val hornySimpDatabase: Lazy<HornySimpDatabase>,
    private val javDockDatabase: Lazy<JavDockDatabase>,
    private val javGuruDatabase: Lazy<JavGuruDatabase>,
    private val javMostDatabase: Lazy<JavMostDatabase>,
    private val leakGalleryDatabase: Lazy<LeakGalleryDatabase>,
    private val missAvDatabase: Lazy<MissAvDatabase>,
    private val onAirDatabase: Lazy<OnAirDatabase>,
    private val perverZijaDatabase: Lazy<PerverZijaDatabase>,
    private val rouVideoDatabase: Lazy<RouVideoDatabase>,
    private val strawberryDatabase: Lazy<StrawberryDatabase>,
    private val strawberryFieldsDatabase: Lazy<StrawberryFieldsDatabase>,
    private val supJavDatabase: Lazy<SupJavDatabase>,
    private val thotvidDatabase: Lazy<ThotvidDatabase>,
    private val wumaobiDatabase: Lazy<WumaobiDatabase>,
    private val xHamsterDatabase: Lazy<XHamsterDatabase>,
    private val xXXTubeDatabase: Lazy<XXXTubeDatabase>,
    private val cosplayPornTubeDatabase: Lazy<CosplayPornTubeDatabase>,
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
            supJavDatabase.get()
                .supJavHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.SUPJAV, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            rouVideoDatabase.get()
                .rouVideoHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.ROUVIDEO, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            xHamsterDatabase.get()
                .xHamsterHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.XHAMSTER, it.videoCode),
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
        ignoreErrors {
            cosplayteleDatabase.get()
                .cosplayteleHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.COSPLAYTELE, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            cosplayboobsDatabase.get()
                .cosplayboobsHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.COSPLAYBOOBS, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            strawberryFieldsDatabase.get()
                .strawberryFieldsHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.STRAWBERRYFIELDS, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            coomerDatabase.get()
                .coomerHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.COOMER, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            leakGalleryDatabase.get()
                .leakgalleryHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.LEAKGALLERY, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            coserDatabase.get()
                .coserHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.COSER, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            fullVideosDatabase.get()
                .fullVideosHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.FULLVIDEOS, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            fuckingSessionDatabase.get()
                .fuckingSessionHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.FUCKINGSESSION, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            hornySimpDatabase.get()
                .hornySimpHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.HORNYSIMP, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            wumaobiDatabase.get()
                .wumaobiHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.WUMAOBI, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            xXXTubeDatabase.get()
                .xxxTubeHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.XXXTUBE, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            cosplayPornTubeDatabase.get()
                .cosplayPornTubeHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.COSPLAYPORNTUBE, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            thotvidDatabase.get()
                .thotvidHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.THOTVID, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            javMostDatabase.get()
                .javMostHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.JAVMOST, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            perverZijaDatabase.get()
                .perverZijaHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.PERVERZIJA, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            javDockDatabase.get()
                .javDockHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.JAVDOCK, it.videoCode),
                    )
                }
        }
        ignoreErrors {
            javGuruDatabase.get()
                .javGuruHistoryDao().getPage(limit, 0).forEach {
                    result += WatchHistoryEntity(
                        coverUrl = it.coverUrl,
                        title = it.title,
                        releaseDate = 0L,
                        watchDate = it.watchDate,
                        videoCode = dishCode(SiteType.JAVGURU, it.videoCode),
                    )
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
            SiteType.SUPJAV -> "supjav"
            SiteType.ROUVIDEO -> "rouvideo"
            SiteType.XHAMSTER -> "xhamster"
            SiteType.BUONDUA -> "buondua"
            SiteType.BLINKGIRL -> "blinkgirl"
            SiteType.COSPLAYTELE -> "cosplaytele"
            SiteType.COSPLAYBOOBS -> "cosplayboobs"
            SiteType.STRAWBERRYFIELDS -> "strawberryfields"
            SiteType.COSER -> "coser"
            SiteType.FULLVIDEOS -> "fullvideos"
            SiteType.FUCKINGSESSION -> "fuckingsession"
            SiteType.HORNYSIMP -> "hornysimp"
            SiteType.REDGIFS -> "redgifs"
            SiteType.XXXTUBE -> "xxxtube"
            SiteType.COSPLAYPORNTUBE -> "cosplayporntube"
            SiteType.THOTVID -> "thotvid"
            SiteType.JAVMOST -> "javmost"
            SiteType.PERVERZIJA -> "perverzija"
            SiteType.JAVDOCK -> "javdock"
            SiteType.JAVGURU -> "javguru"
            SiteType.COOMER -> "coomer"
            SiteType.LEAKGALLERY -> "leakgallery"
            SiteType.WUMAOBI -> "wumaobi"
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
                "supjav" -> SiteType.SUPJAV
                "rouvideo" -> SiteType.ROUVIDEO
                "xhamster" -> SiteType.XHAMSTER
                "buondua" -> SiteType.BUONDUA
                "blinkgirl" -> SiteType.BLINKGIRL
                "cosplaytele" -> SiteType.COSPLAYTELE
                "cosplayboobs" -> SiteType.COSPLAYBOOBS
                "strawberryfields" -> SiteType.STRAWBERRYFIELDS
                "coser" -> SiteType.COSER
                "fullvideos" -> SiteType.FULLVIDEOS
                "fuckingsession" -> SiteType.FUCKINGSESSION
                "hornysimp" -> SiteType.HORNYSIMP
                "redgifs" -> SiteType.REDGIFS
                "xxxtube" -> SiteType.XXXTUBE
                "cosplayporntube" -> SiteType.COSPLAYPORNTUBE
                "thotvid" -> SiteType.THOTVID
                "javmost" -> SiteType.JAVMOST
                "perverzija" -> SiteType.PERVERZIJA
                "javdock" -> SiteType.JAVDOCK
                "javguru" -> SiteType.JAVGURU
                "coomer" -> SiteType.COOMER
                "leakgallery" -> SiteType.LEAKGALLERY
                "wumaobi" -> SiteType.WUMAOBI
                else -> null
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
