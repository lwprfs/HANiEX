package com.yenaly.han1meviewer.util

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.ui.component.player.PipSupport

@Singleton
class PlayerOrientation @Inject constructor() {

    var mode: String
        get() = Preferences.preferenceSp.getString(KEY, AUTO).takeIf {
            it == LANDSCAPE || it == PORTRAIT
        } ?: AUTO
        set(value) {
            Preferences.preferenceSp.edit().putString(KEY, value).apply()
        }

    @Volatile
    var userRotated = false

    /**
     * Orientation to request for fullscreen. "Landscape"/"Portrait" are forced; in "Auto" a portrait
     * video (taller than wide) gets portrait fullscreen and everything else gets landscape.
     */
    fun fullscreenRequest(): Int {
        val portrait = when (mode) {
            PORTRAIT -> true
            LANDSCAPE -> false
            else -> PipSupport.instance().videoAspect.let { it > 0f && it < 1f }
        }
        return if (portrait) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    /**
     * Switches the activity to the fullscreen orientation. Some devices ignore a sensor-based request
     * (rotation lock, device lying flat, OEM quirks) and stay in portrait, so if the screen has not
     * rotated shortly after we fall back to a hard lock.
     */
    fun enterFullscreen(activity: Activity?) {
        if (activity == null) return
        val target = fullscreenRequest()
        val wantPortrait = target == ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        activity.requestedOrientation = target
        handler.postDelayed({
            if (activity.isFinishing || activity.isDestroyed) return@postDelayed
            if (activity.requestedOrientation != target) return@postDelayed
            val isPortrait =
                activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
            if (isPortrait != wantPortrait) {
                activity.requestedOrientation =
                    if (wantPortrait) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
        }, FALLBACK_LOCK_DELAY_MS)
    }

    fun rotateTarget(activity: Activity): Int {
        val landscape = activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        return if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    fun rotate(activity: Activity) {
        userRotated = true
        activity.requestedOrientation = rotateTarget(activity)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var overlays = 0

    fun overlayEntered() {
        overlays++
    }

    fun overlayLeft(activity: Activity?) {
        overlays--

        handler.post {
            if (overlays <= 0 && userRotated) {
                userRotated = false
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    companion object {
        private const val FALLBACK_LOCK_DELAY_MS = 600L
        const val AUTO = "auto"
        const val LANDSCAPE = "landscape"
        const val PORTRAIT = "portrait"
        private const val KEY = "player_fullscreen_orientation"
        fun instance(): PlayerOrientation = SiteObjectsEntryPoint.get(applicationContext).playerOrientation()
    }
}
