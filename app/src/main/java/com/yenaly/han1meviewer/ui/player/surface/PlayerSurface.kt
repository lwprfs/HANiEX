package com.yenaly.han1meviewer.ui.player.surface

import android.graphics.SurfaceTexture
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.ui.player.HanimePlayerController
import com.yenaly.han1meviewer.ui.player.kernel.KernelType
import kotlin.math.roundToInt

@Composable
fun rememberMovablePlayerSurface(
    controller: HanimePlayerController,
): @Composable (Modifier, IntSize?) -> Unit {
    return remember(controller) {
        var savedSurfaceTexture: SurfaceTexture? = null
        movableContentOf { modifier: Modifier, maxRenderSize: IntSize? ->
            Box(modifier = modifier, propagateMinConstraints = true) {
                AndroidView(
                    factory = { context ->
                        TextureView(context).apply {
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {

                                override fun onSurfaceTextureAvailable(
                                    surfaceTexture: SurfaceTexture,
                                    width: Int,
                                    height: Int,
                                ) {
                                    val saved = savedSurfaceTexture
                                    if (saved == null) {
                                        savedSurfaceTexture = surfaceTexture
                                        controller.attachSurfaceTexture(surfaceTexture)
                                    } else if (saved !== surfaceTexture) {
                                        setSurfaceTexture(saved)
                                    }
                                    controller.onSurfaceSizeChanged(width, height)
                                }

                                override fun onSurfaceTextureSizeChanged(
                                    surfaceTexture: SurfaceTexture,
                                    width: Int,
                                    height: Int,
                                ) {
                                    controller.onSurfaceSizeChanged(width, height)
                                }

                                override fun onSurfaceTextureDestroyed(
                                    surfaceTexture: SurfaceTexture,
                                ): Boolean {
                                    return false
                                }

                                override fun onSurfaceTextureUpdated(
                                    surfaceTexture: SurfaceTexture,
                                ) = Unit
                            }
                        }
                    },
                    modifier = Modifier.mpvRenderTarget(controller, maxRenderSize),
                )
            }
        }
    }
}

@Composable
private fun Modifier.mpvRenderTarget(
    controller: HanimePlayerController,
    maxRenderSize: IntSize?,
): Modifier {
    if (controller.kernelType != KernelType.MpvPlayer) return this
    val video by controller.uiState.collectAsStateWithLifecycle()
    val bounds = maxRenderSize ?: LocalWindowInfo.current.containerSize
    if (bounds.width <= 0 || bounds.height <= 0) return this
    val hasVideoSize = video.videoWidth > 0 && video.videoHeight > 0
    val videoWidth = if (hasVideoSize) video.videoWidth else bounds.width
    val videoHeight = if (hasVideoSize) video.videoHeight else bounds.height
    val renderScale = minOf(bounds.width.toFloat() / videoWidth, bounds.height.toFloat() / videoHeight)
    return clipToBounds().layout { measurable, constraints ->
        val viewportWidth = constraints.constrainWidth(bounds.width)
        val viewportHeight = constraints.constrainHeight(bounds.height)
        val texture = measurable.measure(Constraints.fixed(bounds.width, bounds.height))
        val displayScale = minOf(viewportWidth.toFloat() / videoWidth, viewportHeight.toFloat() / videoHeight)
        val scale = displayScale / renderScale
        layout(viewportWidth, viewportHeight) {
            val x = ((viewportWidth - bounds.width * scale) / 2).roundToInt()
            val y = ((viewportHeight - bounds.height * scale) / 2).roundToInt()
            texture.placeWithLayer(x, y) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
            }
        }
    }
}
