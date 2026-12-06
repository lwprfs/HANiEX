package com.yenaly.han1meviewer.ui.component

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.preview.ComponentPreview

@Composable
fun InfoDialog(
    visible: Boolean,
    title: String,
    message: String? = null,
    confirmText: String = stringResource(R.string.confirm),
    cancelable: Boolean = true,
    content: (@Composable () -> Unit)? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit = onConfirm,
) {
    HanimeDialog(
        visible = visible,
        title = title,
        onDismiss = onDismiss,
        cancelable = cancelable,
        message = message,
        content = content,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText)
            }
        },
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun InfoDialogPreview() {
    ComponentPreview {
        InfoDialog(
            visible = true,
            title = "注意",
            message = "自定义镜像站地址不合法",
            onConfirm = {},
        )
    }
}
