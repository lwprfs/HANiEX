package com.yenaly.han1meviewer.ui.component

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.ui.preview.ComponentPreview

@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    message: String?,

    confirmText: String?,
    dismissText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelable: Boolean = true,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,

    content: (@Composable () -> Unit)? = null,
) {
    HanimeDialog(
        visible = visible,
        title = title,
        onDismiss = onDismiss,
        cancelable = cancelable,
        message = message,
        content = content,
        confirmButton = {
            confirmText?.let {
                TextButton(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    colors = if (destructive) {
                        ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    } else {
                        ButtonDefaults.textButtonColors()
                    },
                ) {
                    Text(it)
                }
            }
        },
        dismissButton = {
            dismissText?.let { TextButton(onClick = onDismiss) { Text(it) } }
        },
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ConfirmDialogPreview() {
    ComponentPreview {
        ConfirmDialog(
            visible = true,
            title = "删除历史记录",
            message = "确定要删除这条记录吗？",
            confirmText = "删除",
            dismissText = "取消",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
