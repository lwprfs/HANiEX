package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

private data class SettingsEntry(
    val titleRes: Int,
    val subtitleRes: Int,
    val path: String,
    val destructive: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberrySiteSettingsScreen(
    onBack: () -> Unit,
    onOpenPath: (path: String, title: String) -> Unit,
) {
    val paths = StrawberryConstants.Paths
    val entries = remember {
        listOf(
            SettingsEntry(R.string.strawberry_change_password, R.string.strawberry_change_password_sub, paths.PASSWORD),
            SettingsEntry(R.string.strawberry_creator_status, R.string.strawberry_creator_status_sub, paths.CREATOR_STATUS),
            SettingsEntry(R.string.strawberry_change_nickname, R.string.strawberry_change_nickname_sub, paths.EDIT_LOGIN),
            SettingsEntry(R.string.strawberry_referral, R.string.strawberry_referral_sub, paths.REFERRAL),
            SettingsEntry(R.string.strawberry_premium, R.string.strawberry_premium_sub, paths.PREMIUM),
            SettingsEntry(R.string.strawberry_replenish, R.string.strawberry_replenish_sub, paths.BALANCE_IN),
            SettingsEntry(R.string.strawberry_withdraw, R.string.strawberry_withdraw_sub, paths.BALANCE_OUT),
            SettingsEntry(R.string.strawberry_delete_account, R.string.strawberry_delete_account_sub, paths.DELETE_ACCOUNT, destructive = true),
        )
    }
    var pendingDestructive by remember { mutableStateOf<SettingsEntry?>(null) }

    pendingDestructive?.let { entry ->
        val title = stringResource(entry.titleRes)
        AlertDialog(
            onDismissRequest = { pendingDestructive = null },
            title = { Text(title) },
            text = { Text(stringResource(R.string.strawberry_delete_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDestructive = null
                    onOpenPath(entry.path, title)
                }) { Text(stringResource(R.string.strawberry_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDestructive = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.strawberry_account_settings)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(entries, key = { it.path }) { entry ->
                val title = stringResource(entry.titleRes)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (entry.destructive) pendingDestructive = entry
                            else onOpenPath(entry.path, title)
                        },
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (entry.destructive) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(entry.subtitleRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
