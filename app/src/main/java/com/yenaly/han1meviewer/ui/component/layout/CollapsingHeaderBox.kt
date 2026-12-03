package com.yenaly.han1meviewer.ui.component.layout

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex

@Composable
fun CollapsingHeaderBox(
    headerVisible: Boolean,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    content: @Composable (contentPaddingTop: Dp) -> Unit,
) {
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val progress by animateFloatAsState(if (headerVisible) 1f else 0f, label = "collapsingHeader")
    val density = LocalDensity.current
    val paddingTop = with(density) { headerHeightPx.toDp() }

    Box(modifier) {
        content(paddingTop)
        if (headerVisible || progress > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { headerHeightPx = it.height }
                    .graphicsLayer {
                        alpha = progress
                        translationY = -headerHeightPx * (1f - progress)
                    }
                    .background(MaterialTheme.colorScheme.background)
                    .zIndex(1f),
            ) {
                header()
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight)
                        )
                        layout(0, 0) { placeable.place(0, 0) }
                    }
                    .graphicsLayer { alpha = 0f },
            ) {
                Box(modifier = Modifier.onSizeChanged { headerHeightPx = it.height }) {
                    header()
                }
            }
        }
    }
}
