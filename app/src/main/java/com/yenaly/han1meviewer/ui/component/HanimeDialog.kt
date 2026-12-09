package com.yenaly.han1meviewer.ui.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo

@Composable
internal fun HanimeDialog(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    cancelable: Boolean = true,
    message: String? = null,
    content: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: @Composable () -> Unit = {},
) {
    if (!visible) return
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    AlertDialog(
        onDismissRequest = { if (cancelable) onDismiss() },
        title = { Text(text = title) },
        text = content ?: message?.let { { DialogBody(windowHeightPx) { Text(text = it) } } },
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}
