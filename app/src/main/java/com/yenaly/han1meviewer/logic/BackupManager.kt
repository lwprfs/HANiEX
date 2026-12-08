package com.yenaly.han1meviewer.logic

import com.yenaly.han1meviewer.di.ServicesEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import javax.inject.Inject
import javax.inject.Singleton
import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.annotation.StringRes
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.FapFolder.common.FapFolderConstants
import com.yenaly.han1meviewer.SitesHub.FapFolder.common.FapFolderSecurePrefs
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderDatabase
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderHistoryEntity
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderCookieJar
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaDatabase
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaHistoryEntity
import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvDatabase
import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvHistoryEntity
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirDatabase
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryDatabase
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryCookieManager
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirHistoryEntity
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.SupJav.data.local.SupJavDatabase
import com.yenaly.han1meviewer.SitesHub.SupJav.data.local.SupJavHistoryEntity
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoDatabase
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoHistoryEntity
import com.yenaly.han1meviewer.SitesHub.XHamster.data.local.XHamsterDatabase
import com.yenaly.han1meviewer.SitesHub.XHamster.data.local.XHamsterHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlDatabase
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaDatabase
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local.CosplayteleDatabase
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local.CosplayteleHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local.CosplayboobsDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local.CosplayboobsHistoryEntity
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Coomer.data.local.CoomerDatabase
import com.yenaly.han1meviewer.SitesHub.Coomer.data.local.CoomerHistoryEntity
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local.LeakGalleryDatabase
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local.LeakGalleryHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Coser.data.local.CoserDatabase
import com.yenaly.han1meviewer.SitesHub.Coser.data.local.CoserHistoryEntity
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.local.FullVideosDatabase
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.local.FullVideosHistoryEntity
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local.FuckingSessionDatabase
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local.FuckingSessionHistoryEntity
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpDatabase
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local.WumaobiDatabase
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local.WumaobiHistoryEntity
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.local.XXXTubeDatabase
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.local.XXXTubeHistoryEntity
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.local.CosplayPornTubeHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.local.ThotvidDatabase
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.local.ThotvidHistoryEntity
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostDatabase
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostHistoryEntity
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.local.PerverZijaDatabase
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.local.PerverZijaHistoryEntity
import com.yenaly.han1meviewer.SitesHub.JavDock.data.local.JavDockDatabase
import com.yenaly.han1meviewer.SitesHub.JavDock.data.local.JavDockHistoryEntity
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.local.JavGuruDatabase
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.local.JavGuruHistoryEntity
import com.yenaly.han1meviewer.logic.local.LocalPlaylist
import com.yenaly.han1meviewer.logic.local.LocalPlaylistStore
import com.yenaly.han1meviewer.logic.dao.CheckInRecordDatabase
import com.yenaly.han1meviewer.logic.dao.DownloadDatabase
import com.yenaly.han1meviewer.logic.dao.HistoryDatabase
import com.yenaly.han1meviewer.logic.dao.MiscellanyDatabase
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.SideDishEntity
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.download.DownloadCategoryEntity
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.entity.download.HanimeCategoryCrossRef
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.OutputStream
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

data class BackupInfo(
    val version: Int,
    val appVersionName: String,
    val appVersionCode: Int,
    val exportedAt: Long,
    val sections: Set<BackupManager.Section>,
    val settingsKeys: Set<String>,
)

class BackupInvalidException(
    val reason: Reason,
    cause: Throwable? = null,
) : Exception(reason.name, cause) {
    enum class Reason { UNREADABLE, NOT_A_BACKUP, EMPTY, NEWER_VERSION }
}

@Singleton
class BackupManager @Inject constructor(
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
    private val checkInRecordDatabase: Lazy<CheckInRecordDatabase>,
    private val downloadDatabase: Lazy<DownloadDatabase>,
    private val historyDatabase: Lazy<HistoryDatabase>,
    private val miscellanyDatabase: Lazy<MiscellanyDatabase>,
    private val fapFolderSecurePrefs: Lazy<FapFolderSecurePrefs>,
    private val localPlaylistStore: Lazy<LocalPlaylistStore>,
    private val strawberryCookieManager: Lazy<StrawberryCookieManager>,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    enum class Section(@StringRes val labelRes: Int, val group: Group) {
        SETTINGS(R.string.backup_section_settings, Group.DATA),
        CHECK_IN(R.string.backup_section_check_in, Group.DATA),
        KEYFRAMES(R.string.backup_section_keyframes, Group.DATA),
        HANIME_HISTORY(R.string.backup_section_hanime_history, Group.DATA),
        DOWNLOADS(R.string.backup_section_downloads, Group.DATA),
        MISSAV_HISTORY(R.string.backup_section_missav_history, Group.DATA),
        HENTAIMAMA_HISTORY(R.string.backup_section_hentaimama_history, Group.DATA),
        ONAIR_HISTORY(R.string.backup_section_onair_history, Group.DATA),
        STRAWBERRY_HISTORY(R.string.backup_section_strawberry_history, Group.DATA),
        FAPFOLDER_HISTORY(R.string.backup_section_fapfolder_history, Group.DATA),
        SUPJAV_HISTORY(R.string.backup_section_supjav_history, Group.DATA),
        ROUVIDEO_HISTORY(R.string.backup_section_rouvideo_history, Group.DATA),
        XHAMSTER_HISTORY(R.string.backup_section_xhamster_history, Group.DATA),
        BUONDUA_HISTORY(R.string.backup_section_buondua_history, Group.DATA),
        BLINKGIRL_HISTORY(R.string.backup_section_blinkgirl_history, Group.DATA),
        COSPLAYTELE_HISTORY(R.string.backup_section_cosplaytele_history, Group.DATA),
        COSPLAYBOOBS_HISTORY(R.string.backup_section_cosplayboobs_history, Group.DATA),
        STRAWBERRYFIELDS_HISTORY(R.string.backup_section_strawberryfields_history, Group.DATA),
        COSER_HISTORY(R.string.backup_section_coser_history, Group.DATA),
        FULLVIDEOS_HISTORY(R.string.backup_section_fullvideos_history, Group.DATA),
        FUCKINGSESSION_HISTORY(R.string.backup_section_fuckingsession_history, Group.DATA),
        HORNYSIMP_HISTORY(R.string.backup_section_hornysimp_history, Group.DATA),
        WUMAOBI_HISTORY(R.string.backup_section_wumaobi_history, Group.DATA),
        XXXTUBE_HISTORY(R.string.backup_section_xxxtube_history, Group.DATA),
        /** Histories of every site that registers a `SiteHistoryStore` (currently CosplayPornTube). */
        SITE_HISTORIES(R.string.backup_section_site_histories, Group.DATA),
        THOTVID_HISTORY(R.string.backup_section_thotvid_history, Group.DATA),
        JAVMOST_HISTORY(R.string.backup_section_javmost_history, Group.DATA),
        PERVERZIJA_HISTORY(R.string.backup_section_perverzija_history, Group.DATA),
        JAVDOCK_HISTORY(R.string.backup_section_javdock_history, Group.DATA),
        JAVGURU_HISTORY(R.string.backup_section_javguru_history, Group.DATA),
        COOMER_HISTORY(R.string.backup_section_coomer_history, Group.DATA),
        LEAKGALLERY_HISTORY(R.string.backup_section_leakgallery_history, Group.DATA),
        LOCAL_PLAYLISTS(R.string.backup_section_local_playlists, Group.DATA),
        COOKIES_HANIME(R.string.backup_section_cookies_hanime, Group.COOKIES),
        COOKIES_MISSAV(R.string.backup_section_cookies_missav, Group.COOKIES),
        COOKIES_HENTAIMAMA(R.string.backup_section_cookies_hentaimama, Group.COOKIES),
        COOKIES_ONAIR(R.string.backup_section_cookies_onair, Group.COOKIES),
        COOKIES_STRAWBERRY(R.string.backup_section_cookies_strawberry, Group.COOKIES),
        COOKIES_FAPFOLDER(R.string.backup_section_cookies_fapfolder, Group.COOKIES),
        COOKIES_ROUVIDEO(R.string.backup_section_cookies_rouvideo, Group.COOKIES),
        COOKIES_XHAMSTER(R.string.backup_section_cookies_xhamster, Group.COOKIES);

        enum class Group { DATA, COOKIES }
    }

    private fun cookieSectionOfKey(key: String): Section? = when {
        key == com.yenaly.han1meviewer.LOGIN_COOKIE ||
                key == com.yenaly.han1meviewer.CLOUDFLARE_COOKIE -> Section.COOKIES_HANIME
        key.startsWith("missav_cf_") -> Section.COOKIES_MISSAV
        key.startsWith("hm_cf_") || key == "hentaimama_auth_cookies" ||
                key.startsWith("hentaimama_user_") -> Section.COOKIES_HENTAIMAMA
        key == KEY_ONAIR_COOKIES -> Section.COOKIES_ONAIR
        key == KEY_STRAWBERRY_COOKIES -> Section.COOKIES_STRAWBERRY
        key == "rouvideo_auth_cookies" || key.startsWith("rouvideo_user_") -> Section.COOKIES_ROUVIDEO
        key == "xhamster_cookies_v1" || key == "xhamster_user_cache" -> Section.COOKIES_XHAMSTER
        else -> null
    }

    @Serializable

    private data class BackupData(
        val version: Int = BACKUP_VERSION,
        val appVersionCode: Int = BuildConfig.VERSION_CODE,
        val appVersionName: String = BuildConfig.VERSION_NAME,
        val exportedAt: Long = System.currentTimeMillis(),
        val settings: Map<String, PreferenceValue>? = null,
        val hKeyframes: List<HKeyframeEntity>? = null,
        val checkInRecords: List<CheckInRecordEntity>? = null,
        val sideDishes: List<SideDishEntity>? = null,
        val watchHistories: List<WatchHistoryEntity>? = null,
        val downloadGroups: List<DownloadGroupEntity>? = null,
        val downloads: List<HanimeDownloadEntity>? = null,
        val downloadCategories: List<DownloadCategoryEntity>? = null,
        val downloadCategoryCrossRefs: List<HanimeCategoryCrossRef>? = null,
        val cookies: Map<String, Map<String, PreferenceValue>>? = null,
        val fapFolderCookies: String? = null,
        val missAvHistories: List<MissAvHistoryEntity>? = null,
        val hentaiMamaHistories: List<HentaiMamaHistoryEntity>? = null,
        val onAirHistories: List<OnAirHistoryEntity>? = null,
        val strawberryHistories: List<StrawberryHistoryEntity>? = null,
        val strawberryCookies: String? = null,
        val fapFolderHistories: List<FapFolderHistoryEntity>? = null,
        val supJavHistories: List<SupJavHistoryEntity>? = null,
        val rouVideoHistories: List<RouVideoHistoryEntity>? = null,
        val xHamsterHistories: List<XHamsterHistoryEntity>? = null,
        val buonduaHistories: List<BuonduaHistoryEntity>? = null,
        val blinkgirlHistories: List<BlinkgirlHistoryEntity>? = null,
        val cosplayteleHistories: List<CosplayteleHistoryEntity>? = null,
        val cosplayboobsHistories: List<CosplayboobsHistoryEntity>? = null,
        val strawberryFieldsHistories: List<StrawberryFieldsHistoryEntity>? = null,
        val coserHistories: List<CoserHistoryEntity>? = null,
        val fullVideosHistories: List<FullVideosHistoryEntity>? = null,
        val fuckingSessionHistories: List<FuckingSessionHistoryEntity>? = null,
        val hornySimpHistories: List<HornySimpHistoryEntity>? = null,
        val wumaobiHistories: List<WumaobiHistoryEntity>? = null,
        val xxxTubeHistories: List<XXXTubeHistoryEntity>? = null,
        /** Read-only: backups made before the registry stored CosplayPornTube here. */
        val cosplayPornTubeHistories: List<CosplayPornTubeHistoryEntity>? = null,
        /** Registry sites' histories as `checkInKey -> site-private JSON`. */
        val siteHistories: Map<String, String>? = null,
        val thotvidHistories: List<ThotvidHistoryEntity>? = null,
        val javMostHistories: List<JavMostHistoryEntity>? = null,
        val perverZijaHistories: List<PerverZijaHistoryEntity>? = null,
        val javDockHistories: List<JavDockHistoryEntity>? = null,
        val javGuruHistories: List<JavGuruHistoryEntity>? = null,
        val coomerHistories: List<CoomerHistoryEntity>? = null,
        val leakgalleryHistories: List<LeakGalleryHistoryEntity>? = null,
        val localPlaylists: List<LocalPlaylist>? = null,
    )

    @Serializable

    private sealed interface PreferenceValue {
        @Serializable
        data class BooleanValue(val value: Boolean) : PreferenceValue

        @Serializable
        data class FloatValue(val value: Float) : PreferenceValue

        @Serializable
        data class IntValue(val value: Int) : PreferenceValue

        @Serializable
        data class LongValue(val value: Long) : PreferenceValue

        @Serializable
        data class StringValue(val value: String) : PreferenceValue

        @Serializable
        data class StringSetValue(val value: Set<String>) : PreferenceValue
    }

    suspend fun exportTo(
        context: Context,
        uri: Uri,
        sections: Set<Section> = Section.entries.toSet(),
    ) {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            exportTo(context, outputStream, sections)
        } ?: error("Unable to open backup file")
    }

    suspend fun inspect(context: Context, uri: Uri): BackupInfo {
        val backup = decode(context, uri)
        val sections = sectionsOf(backup)
        if (sections.isEmpty()) throw BackupInvalidException(BackupInvalidException.Reason.EMPTY)
        return BackupInfo(
            version = backup.version,
            appVersionName = backup.appVersionName,
            appVersionCode = backup.appVersionCode,
            exportedAt = backup.exportedAt,
            sections = sections,
            settingsKeys = backup.settings?.keys.orEmpty(),
        )
    }

    private fun decode(context: Context, uri: Uri): BackupData {
        val text = try {
            context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
        } catch (e: Exception) {
            throw BackupInvalidException(BackupInvalidException.Reason.UNREADABLE, e)
        } ?: throw BackupInvalidException(BackupInvalidException.Reason.UNREADABLE)
        val backup = try {
            json.decodeFromString<BackupData>(text)
        } catch (e: Exception) {
            throw BackupInvalidException(BackupInvalidException.Reason.NOT_A_BACKUP, e)
        }
        if (backup.version > BACKUP_VERSION) {
            throw BackupInvalidException(BackupInvalidException.Reason.NEWER_VERSION)
        }
        return backup
    }

    private fun sectionsOf(backup: BackupData): Set<Section> = buildSet {
        if (backup.settings != null) add(Section.SETTINGS)
        if (backup.hKeyframes != null) add(Section.KEYFRAMES)
        if (backup.checkInRecords != null || backup.sideDishes != null) add(Section.CHECK_IN)
        if (backup.watchHistories != null) add(Section.HANIME_HISTORY)
        if (backup.downloadGroups != null || backup.downloads != null ||
            backup.downloadCategories != null || backup.downloadCategoryCrossRefs != null
        ) add(Section.DOWNLOADS)
        if (backup.missAvHistories != null) add(Section.MISSAV_HISTORY)
        if (backup.hentaiMamaHistories != null) add(Section.HENTAIMAMA_HISTORY)
        if (backup.onAirHistories != null) add(Section.ONAIR_HISTORY)
        if (backup.strawberryHistories != null) add(Section.STRAWBERRY_HISTORY)
        if (backup.fapFolderHistories != null) add(Section.FAPFOLDER_HISTORY)
        if (backup.supJavHistories != null) add(Section.SUPJAV_HISTORY)
        if (backup.rouVideoHistories != null) add(Section.ROUVIDEO_HISTORY)
        if (backup.xHamsterHistories != null) add(Section.XHAMSTER_HISTORY)
        if (backup.buonduaHistories != null) add(Section.BUONDUA_HISTORY)
        if (backup.blinkgirlHistories != null) add(Section.BLINKGIRL_HISTORY)
        if (backup.cosplayteleHistories != null) add(Section.COSPLAYTELE_HISTORY)
        if (backup.cosplayboobsHistories != null) add(Section.COSPLAYBOOBS_HISTORY)
        if (backup.strawberryFieldsHistories != null) add(Section.STRAWBERRYFIELDS_HISTORY)
        if (backup.coserHistories != null) add(Section.COSER_HISTORY)
        if (backup.fullVideosHistories != null) add(Section.FULLVIDEOS_HISTORY)
        if (backup.fuckingSessionHistories != null) add(Section.FUCKINGSESSION_HISTORY)
        if (backup.hornySimpHistories != null) add(Section.HORNYSIMP_HISTORY)
        if (backup.wumaobiHistories != null) add(Section.WUMAOBI_HISTORY)
        if (backup.xxxTubeHistories != null) add(Section.XXXTUBE_HISTORY)
        if (backup.siteHistories != null || backup.cosplayPornTubeHistories != null) add(Section.SITE_HISTORIES)
        if (backup.thotvidHistories != null) add(Section.THOTVID_HISTORY)
        if (backup.javMostHistories != null) add(Section.JAVMOST_HISTORY)
        if (backup.javGuruHistories != null) add(Section.JAVGURU_HISTORY)
        if (backup.coomerHistories != null) add(Section.COOMER_HISTORY)
        if (backup.leakgalleryHistories != null) add(Section.LEAKGALLERY_HISTORY)
        if (backup.localPlaylists != null) add(Section.LOCAL_PLAYLISTS)
        backup.cookies?.keys?.forEach { name ->
            Section.entries.firstOrNull { it.name == name && it.group == Section.Group.COOKIES }
                ?.let { add(it) }
        }
        if (!backup.fapFolderCookies.isNullOrBlank()) add(Section.COOKIES_FAPFOLDER)
        if (!backup.strawberryCookies.isNullOrBlank()) add(Section.COOKIES_STRAWBERRY)
    }

    suspend fun importFrom(
        context: Context,
        uri: Uri,
        sections: Set<Section> = Section.entries.toSet(),
        settingsKeyFilter: ((String) -> Boolean)? = null,
    ) {
        val backup = decode(context, uri)

        backup.hKeyframes?.takeIf { Section.KEYFRAMES in sections }?.let { hKeyframes ->
            miscellanyDatabase.get().hKeyframeDao.apply {
                deleteAll()
                insertAll(hKeyframes)
            }
        }

        backup.checkInRecords?.takeIf { Section.CHECK_IN in sections }?.let { checkInRecords ->
            checkInRecordDatabase.get().checkInDao().apply {
                deleteAll()
                insertAll(checkInRecords.map { it.normalizeSideDishes() })
            }
        }

        backup.sideDishes?.takeIf { Section.CHECK_IN in sections }?.let { sideDishes ->
            checkInRecordDatabase.get().sideDishDao().apply {
                deleteAll()
                insertAll(sideDishes)
            }
        }

        backup.watchHistories?.takeIf { Section.HANIME_HISTORY in sections }?.let { watchHistories ->
            historyDatabase.get().watchHistory.apply {
                deleteAll()
                insertAll(watchHistories)
            }
        }

        if (Section.DOWNLOADS in sections && (backup.downloadGroups != null ||
                    backup.downloads != null ||
                    backup.downloadCategories != null || backup.downloadCategoryCrossRefs != null)
        ) {
            val downloadGroups = backup.downloadGroups.orEmpty()
            val groupIds = downloadGroups.mapTo(mutableSetOf()) { it.id } +
                    DownloadGroupEntity.DEFAULT_GROUP_ID
            val downloads = backup.downloads.orEmpty().map { download ->
                if (download.groupId in groupIds) {
                    download
                } else {
                    download.copy(groupId = DownloadGroupEntity.DEFAULT_GROUP_ID)
                }
            }
            val downloadCategories = backup.downloadCategories.orEmpty()
            val downloadIds = downloads.mapTo(mutableSetOf()) { it.id }
            val categoryIds = downloadCategories.mapTo(mutableSetOf()) { it.id }
            val crossRefs = backup.downloadCategoryCrossRefs.orEmpty().filter { crossRef ->
                crossRef.videoId in downloadIds && crossRef.categoryId in categoryIds
            }

            downloadDatabase.get().apply {
                downloadCategoryDao.deleteAllCrossRefs()
                hanimeDownloadDao.deleteAll()
                downloadCategoryDao.deleteAllCategories()
                downloadGroupDao.deleteAll()
                downloadGroupDao.insertAll(downloadGroups)
                downloadGroupDao.insertDefaultGroup()
                downloadCategoryDao.insertAllCategories(downloadCategories)
                hanimeDownloadDao.insertAll(downloads)
                downloadCategoryDao.insertAllCrossRefs(crossRefs)
            }
        }

        backup.missAvHistories?.takeIf { Section.MISSAV_HISTORY in sections }?.let {
            missAvDatabase.get().missAvHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.hentaiMamaHistories?.takeIf { Section.HENTAIMAMA_HISTORY in sections }?.let {
            hentaiMamaDatabase.get().historyDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.onAirHistories?.takeIf { Section.ONAIR_HISTORY in sections }?.let {
            onAirDatabase.get().onAirHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.strawberryHistories?.takeIf { Section.STRAWBERRY_HISTORY in sections }?.let {
            strawberryDatabase.get().strawberryHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.strawberryCookies?.takeIf { Section.COOKIES_STRAWBERRY in sections }?.let {
            strawberryCookieManager.get().saveCookies(it)
        }
        backup.fapFolderHistories?.takeIf { Section.FAPFOLDER_HISTORY in sections }?.let {
            fapFolderDatabase.get().fapFolderHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }

        backup.supJavHistories?.takeIf { Section.SUPJAV_HISTORY in sections }?.let {
            supJavDatabase.get().supJavHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.rouVideoHistories?.takeIf { Section.ROUVIDEO_HISTORY in sections }?.let {
            rouVideoDatabase.get().rouVideoHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.xHamsterHistories?.takeIf { Section.XHAMSTER_HISTORY in sections }?.let {
            xHamsterDatabase.get().xHamsterHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.buonduaHistories?.takeIf { Section.BUONDUA_HISTORY in sections }?.let {
            buonduaDatabase.get().buonduaHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.blinkgirlHistories?.takeIf { Section.BLINKGIRL_HISTORY in sections }?.let {
            blinkgirlDatabase.get().blinkgirlHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.cosplayteleHistories?.takeIf { Section.COSPLAYTELE_HISTORY in sections }?.let {
            cosplayteleDatabase.get().cosplayteleHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.cosplayboobsHistories?.takeIf { Section.COSPLAYBOOBS_HISTORY in sections }?.let {
            cosplayboobsDatabase.get().cosplayboobsHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.strawberryFieldsHistories?.takeIf { Section.STRAWBERRYFIELDS_HISTORY in sections }?.let {
            strawberryFieldsDatabase.get().strawberryFieldsHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.coserHistories?.takeIf { Section.COSER_HISTORY in sections }?.let {
            coserDatabase.get().coserHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.fullVideosHistories?.takeIf { Section.FULLVIDEOS_HISTORY in sections }?.let {
            fullVideosDatabase.get().fullVideosHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.fuckingSessionHistories?.takeIf { Section.FUCKINGSESSION_HISTORY in sections }?.let {
            fuckingSessionDatabase.get().fuckingSessionHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.hornySimpHistories?.takeIf { Section.HORNYSIMP_HISTORY in sections }?.let {
            hornySimpDatabase.get().hornySimpHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.wumaobiHistories?.takeIf { Section.WUMAOBI_HISTORY in sections }?.let {
            wumaobiDatabase.get().wumaobiHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.coomerHistories?.takeIf { Section.COOMER_HISTORY in sections }?.let {
            coomerDatabase.get().coomerHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.leakgalleryHistories?.takeIf { Section.LEAKGALLERY_HISTORY in sections }?.let {
            leakGalleryDatabase.get().leakgalleryHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.xxxTubeHistories?.takeIf { Section.XXXTUBE_HISTORY in sections }?.let {
            xXXTubeDatabase.get().xxxTubeHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        if (Section.SITE_HISTORIES in sections) {
            backup.siteHistories?.forEach { (key, payload) ->
                runCatching { com.yenaly.han1meviewer.sites.SiteRegistry.importSiteHistory(key, payload) }
            }
            val legacy = backup.cosplayPornTubeHistories
            if (legacy != null && backup.siteHistories?.containsKey("cosplayporntube") != true) {
                runCatching {
                    com.yenaly.han1meviewer.sites.SiteRegistry.importSiteHistory(
                        "cosplayporntube",
                        json.encodeToString(
                            kotlinx.serialization.builtins.ListSerializer(
                                CosplayPornTubeHistoryEntity.serializer()
                            ),
                            legacy,
                        ),
                    )
                }
            }
        }
        backup.thotvidHistories?.takeIf { Section.THOTVID_HISTORY in sections }?.let {
            thotvidDatabase.get().thotvidHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.javMostHistories?.takeIf { Section.JAVMOST_HISTORY in sections }?.let {
            javMostDatabase.get().javMostHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.perverZijaHistories?.takeIf { Section.PERVERZIJA_HISTORY in sections }?.let {
            perverZijaDatabase.get().perverZijaHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.javDockHistories?.takeIf { Section.JAVDOCK_HISTORY in sections }?.let {
            javDockDatabase.get().javDockHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.javGuruHistories?.takeIf { Section.JAVGURU_HISTORY in sections }?.let {
            javGuruDatabase.get().javGuruHistoryDao().apply {
                deleteAll(); insertAll(it)
            }
        }
        backup.localPlaylists?.takeIf { Section.LOCAL_PLAYLISTS in sections }?.let {
            localPlaylistStore.get().replaceAll(it)
        }

        backup.settings?.takeIf { Section.SETTINGS in sections }?.let { settings ->
            applyPrefs(
                if (settingsKeyFilter == null) settings
                else settings.filterKeys(settingsKeyFilter)
            )
        }

        backup.cookies?.forEach { (sectionName, prefs) ->
            val section = Section.entries.firstOrNull { it.name == sectionName } ?: return@forEach
            if (section in sections) applyPrefs(prefs)
        }

        if (Section.COOKIES_FAPFOLDER in sections) {
            backup.fapFolderCookies?.takeIf { it.isNotBlank() }?.let { raw ->
                fapFolderSecurePrefs.get().instance.edit(commit = true) {
                    putString(FapFolderConstants.PREF_FAPFOLDER_COOKIES_RAW, raw)
                }
                ignoreErrors { FapFolderCookieJar().restoreFromPreferences() }
            }
        }
    }

    private fun applyPrefs(settings: Map<String, PreferenceValue>) {
        Preferences.preferenceSp.edit {
            settings.forEach { (key, value) ->
                when (value) {
                    is PreferenceValue.BooleanValue -> putBoolean(key, value.value)
                    is PreferenceValue.FloatValue -> putFloat(key, value.value)
                    is PreferenceValue.IntValue -> putInt(key, value.value)
                    is PreferenceValue.LongValue -> putLong(key, value.value)
                    is PreferenceValue.StringSetValue -> putStringSet(key, value.value)
                    is PreferenceValue.StringValue -> putString(key, value.value)
                }
            }
        }
    }

    private suspend fun exportTo(
        context: Context,
        outputStream: OutputStream,
        sections: Set<Section>,
    ) {
        val allPrefs = Preferences.preferenceSp.all.mapValuesNotNull { (_, value) ->
            value.toPreferenceValue()
        }
        val settings = allPrefs.filterKeys { cookieSectionOfKey(it) == null }
        val cookies = Section.entries
            .filter { it.group == Section.Group.COOKIES && it in sections }
            .associate { section ->
                section.name to allPrefs.filterKeys { cookieSectionOfKey(it) == section }
            }
        val checkInDb = checkInRecordDatabase.get()
        val backup = BackupData(
            settings = if (Section.SETTINGS in sections) settings else null,
            hKeyframes = if (Section.KEYFRAMES in sections)
                miscellanyDatabase.get().hKeyframeDao.getAll() else null,
            checkInRecords = if (Section.CHECK_IN in sections)
                checkInDb.checkInDao().getAllRecords() else null,
            sideDishes = if (Section.CHECK_IN in sections)
                checkInDb.sideDishDao().getAll() else null,
            watchHistories = if (Section.HANIME_HISTORY in sections)
                historyDatabase.get().watchHistory.getAll() else null,
            downloadGroups = if (Section.DOWNLOADS in sections)
                downloadDatabase.get().downloadGroupDao.getAllGroupsOnce() else null,
            downloads = if (Section.DOWNLOADS in sections)
                downloadDatabase.get().hanimeDownloadDao.getAll() else null,
            downloadCategories = if (Section.DOWNLOADS in sections)
                downloadDatabase.get().downloadCategoryDao.getAllCategoriesOnce() else null,
            downloadCategoryCrossRefs = if (Section.DOWNLOADS in sections)
                downloadDatabase.get().downloadCategoryDao.getAllCrossRefs() else null,
            cookies = cookies.takeIf { it.isNotEmpty() },
            fapFolderCookies = if (Section.COOKIES_FAPFOLDER in sections) {
                runCatching {
                    fapFolderSecurePrefs.get().instance.getString(
                        FapFolderConstants.PREF_FAPFOLDER_COOKIES_RAW, null
                    ) ?: fapFolderSecurePrefs.get().readFallback(
                        FapFolderConstants.PREF_FAPFOLDER_COOKIES_RAW
                    )
                }.getOrNull()
            } else null,
            missAvHistories = if (Section.MISSAV_HISTORY in sections)
                missAvDatabase.get().missAvHistoryDao().getAllHistorySync() else null,
            hentaiMamaHistories = if (Section.HENTAIMAMA_HISTORY in sections)
                hentaiMamaDatabase.get().historyDao().getAll() else null,
            onAirHistories = if (Section.ONAIR_HISTORY in sections)
                onAirDatabase.get().onAirHistoryDao().getAll() else null,
            strawberryHistories = if (Section.STRAWBERRY_HISTORY in sections)
                strawberryDatabase.get().strawberryHistoryDao().getAll() else null,
            strawberryCookies = if (Section.COOKIES_STRAWBERRY in sections)
                strawberryCookieManager.get().cookiesRaw else null,
            fapFolderHistories = if (Section.FAPFOLDER_HISTORY in sections)
                fapFolderDatabase.get().fapFolderHistoryDao().getAll() else null,
            supJavHistories = if (Section.SUPJAV_HISTORY in sections)
                supJavDatabase.get().supJavHistoryDao().getAllHistorySync() else null,
            rouVideoHistories = if (Section.ROUVIDEO_HISTORY in sections)
                rouVideoDatabase.get().rouVideoHistoryDao().getAllHistorySync() else null,
            xHamsterHistories = if (Section.XHAMSTER_HISTORY in sections)
                xHamsterDatabase.get().xHamsterHistoryDao().getAllHistorySync() else null,
            buonduaHistories = if (Section.BUONDUA_HISTORY in sections)
                buonduaDatabase.get().buonduaHistoryDao().getAllHistorySync() else null,
            blinkgirlHistories = if (Section.BLINKGIRL_HISTORY in sections)
                blinkgirlDatabase.get().blinkgirlHistoryDao().getAllHistorySync() else null,
            cosplayteleHistories = if (Section.COSPLAYTELE_HISTORY in sections)
                cosplayteleDatabase.get().cosplayteleHistoryDao().getAllHistorySync() else null,
            cosplayboobsHistories = if (Section.COSPLAYBOOBS_HISTORY in sections)
                cosplayboobsDatabase.get().cosplayboobsHistoryDao().getAllHistorySync() else null,
            strawberryFieldsHistories = if (Section.STRAWBERRYFIELDS_HISTORY in sections)
                strawberryFieldsDatabase.get().strawberryFieldsHistoryDao().getAllHistorySync() else null,
            coserHistories = if (Section.COSER_HISTORY in sections)
                coserDatabase.get().coserHistoryDao().getAllHistorySync() else null,
            fullVideosHistories = if (Section.FULLVIDEOS_HISTORY in sections)
                fullVideosDatabase.get().fullVideosHistoryDao().getAllHistorySync() else null,
            fuckingSessionHistories = if (Section.FUCKINGSESSION_HISTORY in sections)
                fuckingSessionDatabase.get().fuckingSessionHistoryDao().getAllHistorySync() else null,
            hornySimpHistories = if (Section.HORNYSIMP_HISTORY in sections)
                hornySimpDatabase.get().hornySimpHistoryDao().getAllHistorySync() else null,
            wumaobiHistories = if (Section.WUMAOBI_HISTORY in sections)
                wumaobiDatabase.get().wumaobiHistoryDao().getAllHistorySync() else null,
            coomerHistories = if (Section.COOMER_HISTORY in sections)
                coomerDatabase.get().coomerHistoryDao().getAllHistorySync() else null,
            leakgalleryHistories = if (Section.LEAKGALLERY_HISTORY in sections)
                leakGalleryDatabase.get().leakgalleryHistoryDao().getAllHistorySync() else null,
            xxxTubeHistories = if (Section.XXXTUBE_HISTORY in sections)
                xXXTubeDatabase.get().xxxTubeHistoryDao().getAllHistorySync() else null,
            siteHistories = if (Section.SITE_HISTORIES in sections)
                com.yenaly.han1meviewer.sites.SiteRegistry.exportSiteHistories().takeIf { it.isNotEmpty() } else null,
            thotvidHistories = if (Section.THOTVID_HISTORY in sections)
                thotvidDatabase.get().thotvidHistoryDao().getAllHistorySync() else null,
            javMostHistories = if (Section.JAVMOST_HISTORY in sections)
                javMostDatabase.get().javMostHistoryDao().getAllHistorySync() else null,
            perverZijaHistories = if (Section.PERVERZIJA_HISTORY in sections)
                perverZijaDatabase.get().perverZijaHistoryDao().getAllHistorySync() else null,
            javDockHistories = if (Section.JAVDOCK_HISTORY in sections)
                javDockDatabase.get().javDockHistoryDao().getAllHistorySync() else null,
            javGuruHistories = if (Section.JAVGURU_HISTORY in sections)
                javGuruDatabase.get().javGuruHistoryDao().getAllHistorySync() else null,
            localPlaylists = if (Section.LOCAL_PLAYLISTS in sections)
                localPlaylistStore.get().playlists.value else null,
        )
        outputStream.bufferedWriter().use { writer ->
            writer.write(json.encodeToString(backup))
        }
    }

    private inline fun <K, V, R : Any> Map<K, V>.mapValuesNotNull(
        transform: (Map.Entry<K, V>) -> R?
    ): Map<K, R> {
        return mapNotNull { entry -> transform(entry)?.let { entry.key to it } }.toMap()
    }

    @Suppress("UNCHECKED_CAST")

    private fun Any?.toPreferenceValue(): PreferenceValue? {
        return when (this) {
            is Boolean -> PreferenceValue.BooleanValue(this)
            is Float -> PreferenceValue.FloatValue(this)
            is Int -> PreferenceValue.IntValue(this)
            is Long -> PreferenceValue.LongValue(this)
            is String -> PreferenceValue.StringValue(this)
            is Set<*> -> PreferenceValue.StringSetValue(this.filterIsInstance<String>().toSet())
            else -> null
        }
    }

    private fun CheckInRecordEntity.normalizeSideDishes(): CheckInRecordEntity {
        if (sideDishes.isBlank()) return this
        val normalized = sideDishes
            .replace("\\u001E", "\u001E")
            .replace("\\u001e", "\u001E")
            .split(",")
            .joinToString(",") { item ->
                if (item.contains("\u001E") || !item.contains("|")) {
                    item
                } else {
                    val title = item.substringBefore("|")
                    val videoCode = item.substringAfter("|", "")
                    if (videoCode.isBlank()) title else "$title\u001E$videoCode"
                }
            }
        return copy(sideDishes = normalized)
    }

    /**
     * Legacy static access for code that cannot be constructor-injected yet. All state lives in the
     * Hilt singleton; remove once callers inject [BackupManager] directly.
     */
    companion object {
        private const val BACKUP_VERSION = 1
        private const val KEY_ONAIR_COOKIES = "onair_cookies_raw"
        private const val KEY_STRAWBERRY_COOKIES = "strawberry_cookies_raw"

        fun get(): BackupManager = ServicesEntryPoint.get(applicationContext).backupManager()

        suspend fun exportTo(
            context: Context,
            uri: Uri,
            sections: Set<Section> = Section.entries.toSet(),
        ) = get().exportTo(context, uri, sections)

        suspend fun inspect(context: Context, uri: Uri): BackupInfo = get().inspect(context, uri)

        suspend fun importFrom(
            context: Context,
            uri: Uri,
            sections: Set<Section> = Section.entries.toSet(),
            settingsKeyFilter: ((String) -> Boolean)? = null,
        ) = get().importFrom(context, uri, sections, settingsKeyFilter)
    }
}
