package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.ui.preview.ComponentPreview

data class TextInputField(
    val label: String? = null,
    val initialValue: String = "",
    val keyboardType: KeyboardType = KeyboardType.Text,
    val placeholder: String? = null,
    val readOnly: Boolean = false,
    val isPassword: Boolean = false,
    val minLines: Int = 1,
    val maxChars: Int? = null,
    val inputFilter: ((Char) -> Boolean)? = null,
)

@Composable
fun TextInputDialog(
    visible: Boolean,
    title: String,
    fields: List<TextInputField>,
    confirmText: String,
    dismissText: String,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
    confirmEnabled: (List<String>) -> Boolean = { true },
) {
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val states = remember(visible, fields.map { it.initialValue }) {
        fields.map { TextFieldState(it.initialValue) }
    }
    HanimeDialog(
        visible = visible,
        title = title,
        onDismiss = onDismiss,
        content = {
            DialogBody(windowHeightPx) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    fields.forEachIndexed { index, field ->
                        val state = states[index]
                        val label: (@Composable TextFieldLabelScope.() -> Unit)? =
                            field.label?.let { text -> { Text(text) } }
                        val placeholder: (@Composable () -> Unit)? =
                            field.placeholder?.let { text -> { Text(text) } }
                        val supportingText: (@Composable () -> Unit)? = field.maxChars?.let { max ->
                            { Text("${state.text.length}/$max") }
                        }
                        val inputTransformation = if (field.inputFilter == null && field.maxChars == null) {
                            null
                        } else {
                            InputTransformation.byValue { current, proposed ->
                                val filtered = field.inputFilter?.let { f -> proposed.filter(f) } ?: proposed
                                if (field.maxChars == null || filtered.length <= field.maxChars) filtered else current
                            }
                        }
                        if (field.isPassword) {
                            OutlinedSecureTextField(
                                state = state,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = enabled,
                                label = label,
                                placeholder = placeholder,
                                supportingText = supportingText,
                                inputTransformation = inputTransformation,
                            )
                        } else {
                            OutlinedTextField(
                                state = state,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = enabled,
                                readOnly = field.readOnly,
                                label = label,
                                placeholder = placeholder,
                                supportingText = supportingText,
                                inputTransformation = inputTransformation,
                                lineLimits = if (field.keyboardType == KeyboardType.Number) {
                                    TextFieldLineLimits.SingleLine
                                } else {
                                    TextFieldLineLimits.MultiLine(minHeightInLines = field.minLines)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = field.keyboardType),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(states.map { it.text.toString() }) },
                enabled = enabled && confirmEnabled(states.map { it.text.toString() }),
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = enabled) {
                Text(dismissText)
            }
        },
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun TextInputDialogPreview() {
    ComponentPreview {
        TextInputDialog(
            visible = true,
            title = "创建新清单",
            fields = listOf(
                TextInputField(label = "标题"),
                TextInputField(label = "介绍", minLines = 3, maxChars = 200, placeholder = "写点什么"),
                TextInputField(label = "密码", isPassword = true),
                TextInputField(label = "位置", keyboardType = KeyboardType.Number, inputFilter = { it.isDigit() }),
            ),
            confirmText = "确认",
            dismissText = "取消",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
