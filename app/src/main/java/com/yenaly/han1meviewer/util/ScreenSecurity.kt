package com.yenaly.han1meviewer.util

import android.app.Activity
import android.view.WindowManager
import com.yenaly.han1meviewer.Preferences

object ScreenSecurity {

    fun apply(activity: Activity) {
        val window = activity.window ?: return
        if (Preferences.hideAppPreview) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun applyToCurrent() {
        ActivityManager.currentActivity.get()?.let { activity ->
            activity.runOnUiThread { apply(activity) }
        }
    }
}
