package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.account

import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.foundation.text.input.TextObfuscationMode
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetworkRepo
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberryPasswordScreen(onBack: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var response by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val mismatch = confirm.isNotEmpty() && new != confirm
    val mismatchText = stringResource(R.string.strawberry_password_mismatch)

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.strawberry_change_password)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val keyboard = KeyboardOptions(keyboardType = KeyboardType.Password)
            OutlinedSecureTextField(
                state = rememberSyncedTextFieldState(old, { old = it }),
                label = { Text(stringResource(R.string.strawberry_old_password)) },
                textObfuscationMode = TextObfuscationMode.Hidden,
                keyboardOptions = keyboard,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedSecureTextField(
                state = rememberSyncedTextFieldState(new, { new = it }),
                label = { Text(stringResource(R.string.strawberry_new_password)) },
                textObfuscationMode = TextObfuscationMode.Hidden,
                keyboardOptions = keyboard,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedSecureTextField(
                state = rememberSyncedTextFieldState(confirm, { confirm = it }),
                label = { Text(stringResource(R.string.strawberry_confirm_password)) },
                textObfuscationMode = TextObfuscationMode.Hidden,
                keyboardOptions = keyboard,
                isError = mismatch,
                supportingText = if (mismatch) ({ Text(mismatchText) }) else null,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = !busy && old.isNotEmpty() && new.isNotEmpty() && new == confirm,
                onClick = {
                    busy = true
                    response = null
                    scope.launch {
                        val r = StrawberryNetworkRepo.instance().changePassword(old, new, confirm)
                        busy = false
                        response = r.message ?: if (r.ok) "OK" else "Failed"
                        if (r.ok) {
                            old = ""
                            new = ""
                            confirm = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.strawberry_submit)) }
            response?.let {
                Text(
                    text = stringResource(R.string.strawberry_server_response) + ": " + it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
