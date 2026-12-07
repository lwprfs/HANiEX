package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlDatabase
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaDatabase
import com.yenaly.han1meviewer.SitesHub.Coomer.data.local.CoomerDatabase
import com.yenaly.han1meviewer.SitesHub.Coser.data.local.CoserDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local.CosplayboobsDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local.CosplayteleDatabase
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderDatabase
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local.FuckingSessionDatabase
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.local.FullVideosDatabase
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaDatabase
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpDatabase
import com.yenaly.han1meviewer.SitesHub.JavDock.data.local.JavDockDatabase
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.local.JavGuruDatabase
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostDatabase
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local.LeakGalleryDatabase
import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvDatabase
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirDatabase
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.local.PerverZijaDatabase
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoDatabase
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryDatabase
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsDatabase
import com.yenaly.han1meviewer.SitesHub.SupJav.data.local.SupJavDatabase
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.local.ThotvidDatabase
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local.WumaobiDatabase
import com.yenaly.han1meviewer.SitesHub.XHamster.data.local.XHamsterDatabase
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.local.XXXTubeDatabase
import com.yenaly.han1meviewer.logic.dao.CheckInRecordDatabase
import com.yenaly.han1meviewer.logic.dao.DownloadDatabase
import com.yenaly.han1meviewer.logic.dao.HistoryDatabase
import com.yenaly.han1meviewer.logic.dao.MiscellanyDatabase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Bridge for code that cannot be constructor-injected yet (legacy `object` repositories and the
 * `getInstance(context)` / `instance` accessors on the Room database classes). The database
 * instances themselves are created and owned by Hilt (see [DatabaseModule] and each
 * `SitesHub/<Site>/di/<Site>Module`); this interface only exposes them.
 *
 * Remove once the last static caller has been converted to constructor injection.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DatabaseEntryPoint {
    fun historyDatabase(): HistoryDatabase
    fun downloadDatabase(): DownloadDatabase
    fun checkInRecordDatabase(): CheckInRecordDatabase
    fun miscellanyDatabase(): MiscellanyDatabase
    fun blinkgirlDatabase(): BlinkgirlDatabase
    fun buonduaDatabase(): BuonduaDatabase
    fun coomerDatabase(): CoomerDatabase
    fun coserDatabase(): CoserDatabase
    fun cosplayboobsDatabase(): CosplayboobsDatabase
    fun cosplayteleDatabase(): CosplayteleDatabase
    fun fapFolderDatabase(): FapFolderDatabase
    fun fuckingSessionDatabase(): FuckingSessionDatabase
    fun fullVideosDatabase(): FullVideosDatabase
    fun hentaiMamaDatabase(): HentaiMamaDatabase
    fun hornySimpDatabase(): HornySimpDatabase
    fun javDockDatabase(): JavDockDatabase
    fun javGuruDatabase(): JavGuruDatabase
    fun javMostDatabase(): JavMostDatabase
    fun leakGalleryDatabase(): LeakGalleryDatabase
    fun missAvDatabase(): MissAvDatabase
    fun onAirDatabase(): OnAirDatabase
    fun perverZijaDatabase(): PerverZijaDatabase
    fun rouVideoDatabase(): RouVideoDatabase
    fun strawberryDatabase(): StrawberryDatabase
    fun strawberryFieldsDatabase(): StrawberryFieldsDatabase
    fun supJavDatabase(): SupJavDatabase
    fun thotvidDatabase(): ThotvidDatabase
    fun wumaobiDatabase(): WumaobiDatabase
    fun xHamsterDatabase(): XHamsterDatabase
    fun xXXTubeDatabase(): XXXTubeDatabase

    companion object {
        fun get(context: Context): DatabaseEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                DatabaseEntryPoint::class.java,
            )
    }
}
