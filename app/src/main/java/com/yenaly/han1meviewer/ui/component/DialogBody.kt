package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

private const val DIALOG_BODY_MAX_HEIGHT_FRACTION = 0.5f

@Composable
internal fun DialogBody(windowHeightPx: Int, content: @Composable () -> Unit) {
    val maxHeight: Dp = if (windowHeightPx <= 0) {
        Dp.Infinity
    } else {
        with(LocalDensity.current) { (windowHeightPx * DIALOG_BODY_MAX_HEIGHT_FRACTION).toDp() }
    }
    Column(
        modifier = Modifier
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState()),
    ) {
        content()
    }
}
