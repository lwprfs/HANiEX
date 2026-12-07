package com.yenaly.han1meviewer.util


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.videoUrlRegex

@Singleton
class ClipboardVideoLinkGuard @Inject constructor() {


    fun findNewVideoCode(): String? {
        val clipText = textFromClipboard?.toString()?.trim().orEmpty()
        if (clipText.isEmpty()) return null

        if (clipText == Preferences.lastHandledClipboard) return null
        Preferences.lastHandledClipboard = clipText

        if (clipText.contains(SELF_SHARE_SUFFIX)) return null

        return videoUrlRegex.find(clipText)?.groupValues?.getOrNull(1)
    }

    companion object {
    private const val SELF_SHARE_SUFFIX = "- From Han1meViewer -"
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): ClipboardVideoLinkGuard = SiteObjectsEntryPoint.get(applicationContext).clipboardVideoLinkGuard()
    }
}
