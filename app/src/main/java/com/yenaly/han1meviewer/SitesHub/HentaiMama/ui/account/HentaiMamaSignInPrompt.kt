package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLoginMode

@Composable
fun HentaiMamaSignInPrompt(
    onOpen: (HentaiMamaLoginMode) -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.hm_acc_signed_out_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message ?: stringResource(R.string.hm_acc_signed_out_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = { onOpen(HentaiMamaLoginMode.LOGIN) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.hm_acc_sign_in)) }
        OutlinedButton(
            onClick = { onOpen(HentaiMamaLoginMode.SIGN_UP) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.PersonAdd, contentDescription = null)
            Text(
                text = stringResource(R.string.hm_acc_sign_up),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        TextButton(onClick = { onOpen(HentaiMamaLoginMode.FORGOT_PASSWORD) }) {
            Text(stringResource(R.string.hm_acc_forgot_password))
        }
    }
}
