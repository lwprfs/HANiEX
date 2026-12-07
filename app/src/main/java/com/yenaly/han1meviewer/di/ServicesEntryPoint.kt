package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
import com.yenaly.han1meviewer.logic.BackupManager
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.ui.component.GlobalDialogs
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.util.HAnalytics
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2
import com.yenaly.han1meviewer.worker.PlaybackPriority
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Bridge for the legacy static accessors on the companions of the app-level services below.
 * Remove together with those companions once every caller is constructor-injected.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ServicesEntryPoint {
    fun playbackPriority(): PlaybackPriority
    fun navigationManager(): NavigationManager
    fun globalDialogs(): GlobalDialogs
    fun hAnalytics(): HAnalytics
    fun siteCheckIn(): SiteCheckIn
    fun networkRepo(): NetworkRepo
    fun backupManager(): BackupManager
    fun databaseRepo(): DatabaseRepo
    fun globalToasts(): GlobalToasts
    fun downloadManager(): HanimeDownloadManagerV2

    companion object {
        fun get(context: Context): ServicesEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                ServicesEntryPoint::class.java,
            )
    }
}
