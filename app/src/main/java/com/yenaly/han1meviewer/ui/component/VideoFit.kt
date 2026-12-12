package com.yenaly.han1meviewer.ui.component

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.media3.common.VideoSize
import com.yenaly.han1meviewer.ui.component.player.PipSupport
import kotlin.math.roundToInt

private const val INLINE_DEFAULT_ASPECT = 16f / 9f
private const val INLINE_MAX_SCREEN_FRACTION = 0.6f

@Composable
fun Modifier.inlinePlayerSize(videoAspect: Float): Modifier {
    val maxHeight = (LocalConfiguration.current.screenHeightDp * INLINE_MAX_SCREEN_FRACTION).dp
    val aspect = videoAspect.takeIf { it.isFinite() && it > 0f } ?: INLINE_DEFAULT_ASPECT
    val inPip = PipSupport.instance().inPip
    return layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = when {
            // In PiP the player must use the whole PiP window (width AND height).
            // The 60%-of-screen cap would otherwise shrink/crop it, because in PiP
            // the "screen" is the PiP window itself.
            inPip && constraints.hasBoundedHeight -> constraints.maxHeight
            inPip -> (width / aspect).roundToInt()
            else -> minOf((width / aspect).roundToInt(), maxHeight.roundToPx())
        }.coerceIn(constraints.minHeight, constraints.maxHeight)
        val placeable = measurable.measure(Constraints.fixed(width, height))
        layout(width, height) { placeable.place(0, 0) }
    }
}

class VideoFitState {
    // Observable so the stretch button can appear/disappear once the real video size is known.
    var aspect by mutableFloatStateOf(0f)
    var stretched: Boolean = false

    fun updateFrom(size: VideoSize) {
        aspect = if (size.width > 0 && size.height > 0) {
            size.width * size.pixelWidthHeightRatio / size.height
        } else 0f
        if (aspect > 0f) PipSupport.instance().updateVideoAspect(aspect)
    }
}

/** A video is "portrait" when it is taller than wide. Square and wider videos count as landscape. */
fun isPortraitVideo(aspect: Float): Boolean = aspect > 0f && aspect < 1f

/**
 * Stretch only makes sense when the video and the screen share the same orientation:
 * landscape video in landscape fullscreen, portrait video in portrait fullscreen.
 * A landscape video in portrait fullscreen (or the reverse) is never stretched.
 */
fun isStretchApplicable(aspect: Float, screenPortrait: Boolean): Boolean =
    aspect > 0f && isPortraitVideo(aspect) == screenPortrait

/** Whether the stretch control should be offered right now (fullscreen + matching orientation). */
@Composable
fun VideoFitState.canStretch(isFullscreen: Boolean): Boolean {
    val screenPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    return isFullscreen && isStretchApplicable(aspect, screenPortrait)
}

fun fitVideoSurface(parent: ViewGroup, surface: View, state: VideoFitState) {
    val w = parent.width
    val h = parent.height
    if (w <= 0 || h <= 0) return
    var targetW = w
    var targetH = h
    val aspect = state.aspect
    // Stretch never applies inside the PiP window, nor when the video and screen orientations differ.
    val stretched = state.stretched && !PipSupport.instance().inPip &&
        isStretchApplicable(aspect, screenPortrait = h > w)
    if (aspect > 0f && !stretched) {
        // Normal "fit": keep the aspect ratio, letterbox/pillarbox the rest.
        val parentIsWider = w.toFloat() / h > aspect
        if (parentIsWider) {
            targetW = (h * aspect).toInt()
        } else {
            targetH = (w / aspect).toInt()
        }
    }
    // When stretched the surface simply fills the whole container (target = w x h), so the picture is
    // stretched to the screen edges instead of being zoomed in and cropped.
    val lp = (surface.layoutParams as? FrameLayout.LayoutParams)
        ?: FrameLayout.LayoutParams(targetW, targetH)
    if (lp.width != targetW || lp.height != targetH || lp.gravity != Gravity.CENTER) {
        lp.width = targetW
        lp.height = targetH
        lp.gravity = Gravity.CENTER
        surface.layoutParams = lp
    }
}

fun installVideoFit(parent: FrameLayout, surface: View, state: VideoFitState) {
    val settle = Runnable {
        fitVideoSurface(parent, surface, state)
        applyStaleSurfaceLayout(parent, surface)
    }
    parent.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
        fitVideoSurface(parent, surface, state)
        parent.removeCallbacks(settle)
        parent.post(settle)
    }
}

private fun applyStaleSurfaceLayout(parent: ViewGroup, surface: View) {
    if (surface.parent !== parent) return
    val lp = surface.layoutParams ?: return
    if (lp.width <= 0 || lp.height <= 0) return
    val left = (parent.width - lp.width) / 2
    val top = (parent.height - lp.height) / 2
    if (surface.width == lp.width && surface.height == lp.height &&
        surface.left == left && surface.top == top
    ) return
    surface.measure(
        View.MeasureSpec.makeMeasureSpec(lp.width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(lp.height, View.MeasureSpec.EXACTLY),
    )
    surface.layout(left, top, left + lp.width, top + lp.height)
}
