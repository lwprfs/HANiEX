package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.MissAV.data.repository.MissAvHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.repository.BlinkgirlHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Buondua.data.repository.BuonduaHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Coomer.data.repository.CoomerHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Coser.data.repository.CoserHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.repository.CosplayboobsHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.repository.CosplayteleHistoryRepo
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderHistoryRepo
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.repository.FuckingSessionHistoryRepo
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.repository.FullVideosHistoryRepo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaHistoryRepo
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.repository.HornySimpHistoryRepo
import com.yenaly.han1meviewer.SitesHub.JavDock.data.repository.JavDockHistoryRepo
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.repository.JavGuruHistoryRepo
import com.yenaly.han1meviewer.SitesHub.JavMost.data.repository.JavMostHistoryRepo
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.repository.LeakGalleryHistoryRepo
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirHistoryRepo
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.repository.PerverZijaHistoryRepo
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.repository.RouVideoHistoryRepo
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.repository.StrawberryFieldsHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryHistoryRepo
import com.yenaly.han1meviewer.SitesHub.SupJav.data.repository.SupJavHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.repository.ThotvidHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.repository.WumaobiHistoryRepo
import com.yenaly.han1meviewer.SitesHub.XHamster.data.repository.XHamsterHistoryRepo
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.repository.XXXTubeHistoryRepo
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Bridge for per-site repositories that are already injectable but still reached from code that
 * is not (objects, composables). One accessor per converted site; remove together with the
 * matching repository companion.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SiteRepoEntryPoint {
    fun missAvHistoryRepo(): MissAvHistoryRepo
    fun blinkgirlHistoryRepo(): BlinkgirlHistoryRepo
    fun buonduaHistoryRepo(): BuonduaHistoryRepo
    fun coomerHistoryRepo(): CoomerHistoryRepo
    fun coserHistoryRepo(): CoserHistoryRepo
    fun cosplayboobsHistoryRepo(): CosplayboobsHistoryRepo
    fun cosplayteleHistoryRepo(): CosplayteleHistoryRepo
    fun fapFolderHistoryRepo(): FapFolderHistoryRepo
    fun fuckingSessionHistoryRepo(): FuckingSessionHistoryRepo
    fun fullVideosHistoryRepo(): FullVideosHistoryRepo
    fun hentaiMamaHistoryRepo(): HentaiMamaHistoryRepo
    fun hornySimpHistoryRepo(): HornySimpHistoryRepo
    fun javDockHistoryRepo(): JavDockHistoryRepo
    fun javGuruHistoryRepo(): JavGuruHistoryRepo
    fun javMostHistoryRepo(): JavMostHistoryRepo
    fun leakGalleryHistoryRepo(): LeakGalleryHistoryRepo
    fun onAirHistoryRepo(): OnAirHistoryRepo
    fun perverZijaHistoryRepo(): PerverZijaHistoryRepo
    fun rouVideoHistoryRepo(): RouVideoHistoryRepo
    fun strawberryFieldsHistoryRepo(): StrawberryFieldsHistoryRepo
    fun strawberryHistoryRepo(): StrawberryHistoryRepo
    fun supJavHistoryRepo(): SupJavHistoryRepo
    fun thotvidHistoryRepo(): ThotvidHistoryRepo
    fun wumaobiHistoryRepo(): WumaobiHistoryRepo
    fun xHamsterHistoryRepo(): XHamsterHistoryRepo
    fun xXXTubeHistoryRepo(): XXXTubeHistoryRepo

    companion object {
        fun get(context: Context): SiteRepoEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                SiteRepoEntryPoint::class.java,
            )
    }
}
