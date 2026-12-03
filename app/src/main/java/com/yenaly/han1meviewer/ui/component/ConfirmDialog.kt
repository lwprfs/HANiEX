package com.yenaly.han1meviewer.ui.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.ui.preview.ComponentPreview

@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    message: String?,
    // 任一按钮文案为 null 时不显示该按钮，用于只有「取消」的选择列表类对话框
    confirmText: String?,
    dismissText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelable: Boolean = true,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    // 自定义正文（例如带图片的说明），非空时忽略 message；自行决定滚动
    content: (@Composable () -> Unit)? = null,
) {
    if (!visible) return
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    AlertDialog(
        onDismissRequest = { if (cancelable) onDismiss() },
        title = { Text(text = title) },
        text = content ?: message?.let { { DialogBody(windowHeightPx) { Text(text = it) } } },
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
