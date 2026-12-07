package com.yenaly.han1meviewer.ui.navigation

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

@Singleton
class SiteChromeVisibility @Inject constructor() {
    var navigationSuiteSuppressed by mutableStateOf(false)

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): SiteChromeVisibility = SiteObjectsEntryPoint.get(applicationContext).siteChromeVisibility()
    }
}
