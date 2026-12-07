package com.yenaly.han1meviewer.ui.component

import com.yenaly.han1meviewer.di.ServicesEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import javax.inject.Inject
import javax.inject.Singleton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.yenaly.han1meviewer.ui.component.GlobalDialogs.Companion.dismiss
import com.yenaly.han1meviewer.ui.component.GlobalDialogs.Companion.show
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class GlobalDialogs @Inject constructor() {
    sealed interface Request {
        val title: String
    }

    data class ConfirmRequest(
        override val title: String,
        val message: String? = null,
        val confirmText: String,
        val dismissText: String? = null,
        val onConfirm: () -> Unit,
        val onCancel: () -> Unit = {},
        val onDismissRequest: () -> Unit = {},
    ) : Request

    data class InputRequest(
        override val title: String,
        val fields: List<TextInputField>,
        val confirmText: String,
        val dismissText: String,
        val onConfirm: (List<String>) -> Unit,
        val onDismiss: () -> Unit = {},
    ) : Request

    data class QueuedRequest(
        val id: Long,
        val request: Request,
    )

    private var nextId = 0L

    private val _queue = MutableStateFlow<List<QueuedRequest>>(emptyList())

    val queue: StateFlow<List<QueuedRequest>> = _queue.asStateFlow()

    fun show(request: Request): Long {
        val id = ++nextId
        _queue.value += QueuedRequest(id, request)
        return id
    }

    fun dismiss(id: Long) {
        _queue.value = _queue.value.filterNot { it.id == id }
    }

    /**
     * Legacy static access for code that cannot be constructor-injected yet. All state lives in the
     * Hilt singleton; remove once callers inject [GlobalDialogs] directly.
     */
    companion object {
        fun get(): GlobalDialogs = ServicesEntryPoint.get(applicationContext).globalDialogs()

        val queue: StateFlow<List<QueuedRequest>>
            get() = get().queue

        fun show(request: Request): Long = get().show(request)

        fun dismiss(id: Long) = get().dismiss(id)
    }
}

@Composable
fun GlobalDialogHost() {
    val queue by GlobalDialogs.queue.collectAsState()
    val head = queue.firstOrNull() ?: return
    when (val req = head.request) {
        is GlobalDialogs.ConfirmRequest -> {
            AlertDialog(
                onDismissRequest = {
                    dismiss(head.id)
                    req.onDismissRequest()
                },
                title = { Text(req.title) },
                text = req.message?.let { { Text(it) } },
                confirmButton = {
                    TextButton(onClick = {
                        dismiss(head.id)
                        req.onConfirm()
                    }) {
                        Text(req.confirmText)
                    }
                },
                dismissButton = req.dismissText?.let { dismissText ->
                    {
                        TextButton(onClick = {
                            dismiss(head.id)
                            req.onCancel()
                        }) {
                            Text(dismissText)
                        }
                    }
                },
            )
        }

        is GlobalDialogs.InputRequest -> {
            TextInputDialog(
                visible = true,
                title = req.title,
                fields = req.fields,
                confirmText = req.confirmText,
                dismissText = req.dismissText,
                onConfirm = { values ->
                    dismiss(head.id)
                    req.onConfirm(values)
                },
                onDismiss = {
                    dismiss(head.id)
                    req.onDismiss()
                },
            )
        }
    }
}
