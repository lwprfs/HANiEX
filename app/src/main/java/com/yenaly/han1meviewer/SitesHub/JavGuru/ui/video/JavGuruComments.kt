package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.video

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruSettings
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComment
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo
import com.yenaly.han1meviewer.ui.component.SiteCommentCard
import com.yenaly.han1meviewer.ui.component.SiteCommentComposer
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader

@Composable
internal fun JavGuruCommentsSection(viewModel: JavGuruVideoViewModel) {
    val state by viewModel.comments.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var replyTo by remember { mutableStateOf<JavGuruComment?>(null) }
    var pendingText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        viewModel.consumeCommentMessage()
    }

    fun send(name: String, email: String, text: String) {
        viewModel.postComment(name, email, text, replyTo)
        replyTo = null
    }

    pendingText?.let { text ->
        JavGuruCommentNameDialog(
            initialName = JavGuruSettings.commentName,
            initialEmail = JavGuruSettings.commentEmail,
            onDismiss = { pendingText = null },
            onConfirm = { name, email ->
                pendingText = null
                send(name, email, text)
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SiteVideoSectionHeader(
            title = stringResource(R.string.xhamster_comments_title, state.comments.count.toString()),
        )
        SiteCommentComposer(
            replyingTo = replyTo?.author,
            sending = state.posting,
            enabled = true,
            onCancelReply = { replyTo = null },
            onSend = { text ->
                val name = JavGuruSettings.commentName.trim()
                if (name.isBlank()) pendingText = text
                else send(name, JavGuruSettings.commentEmail.trim(), text)
            },
        )
        if (state.comments.items.isEmpty()) {
            Text(
                text = stringResource(R.string.xh_no_comments),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.comments.items.forEach { comment ->
            SiteCommentCard(
                author = comment.author,
                avatarUrl = null,
                text = comment.text,
                dateText = comment.date.takeIf { it.isNotBlank() },
                isReply = comment.depth > 1,
                replyToName = comment.replyTo.takeIf { it.isNotBlank() },
                onReply = if (JavGuruRepo.canReplyTo(comment)) {
                    { replyTo = comment }
                } else null,
            )
        }
    }
}

@Composable
private fun JavGuruCommentNameDialog(
    initialName: String,
    initialEmail: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, email: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.javguru_comment_name_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.javguru_comment_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.javguru_comment_email)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), email.trim()) },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
