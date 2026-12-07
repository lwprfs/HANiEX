package com.yenaly.han1meviewer.SitesHub.LeakGallery.common

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Singleton
class LeakGallerySession @Inject constructor() {

    private val _epoch = MutableStateFlow(0)
    val epoch: StateFlow<Int> get() = _epoch

    fun bump() {
        _epoch.value = _epoch.value + 1
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): LeakGallerySession = SiteObjectsEntryPoint.get(applicationContext).leakGallerySession()
    }
}
