package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.auth

import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryAuthRepo
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryCookieManager
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryCredentialsStore
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberryLoginScreen(
    onBack: () -> Unit,
    onOpenRegister: () -> Unit,
    onSuccess: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var challenge by remember { mutableStateOf<StrawberryAuthRepo.CaptchaChallenge?>(null) }
    var captchaLoading by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf(StrawberryCredentialsStore.instance().username()) }
    var password by remember { mutableStateOf(StrawberryCredentialsStore.instance().password()) }
    var captchaAnswer by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var captchaNonce by remember { mutableStateOf(0L) }
    var preserveErrorOnRefresh by remember { mutableStateOf(false) }
    val captchaRequired = challenge?.captchaRequired ?: true

    fun refreshChallenge() {
        captchaLoading = true
        challenge = null
        if (!preserveErrorOnRefresh) {
            errorMessage = null
        }
        preserveErrorOnRefresh = false
        captchaAnswer = ""
        scope.launch {
            try {
                StrawberryAuthRepo.instance().fetchLoginCaptcha().collect { ch ->
                    challenge = ch
                    captchaLoading = false
                }
            } catch (e: Exception) {
                captchaLoading = false
                errorMessage = e.message ?: applicationContext.getString(R.string.strawberry_failed_to_load_captcha)
            }
        }
    }

    LaunchedEffect(captchaNonce) { refreshChallenge() }

    fun doLogin() {
        if (challenge == null) return
        scope.launch {
            submitting = true
            errorMessage = null
            StrawberryAuthRepo.instance().login(
                challenge = challenge!!,
                username = username.trim(),
                password = password,
                captchaAnswer = captchaAnswer,
            ).collect { result ->
                submitting = false
                when (result) {
                    is StrawberryAuthRepo.AuthResult.Success -> {
                        StrawberryCredentialsStore.instance().save(username.trim(), password)
                        GlobalToasts.show(
                            applicationContext.getString(R.string.strawberry_logged_in_successfully),
                            level = GlobalToasts.ToastLevel.SUCCESS,
                        )
                        onSuccess()
                    }
                    is StrawberryAuthRepo.AuthResult.LoginRequired -> {
                        errorMessage = applicationContext.getString(R.string.strawberry_your_session_was_rejected_try_again)
                        preserveErrorOnRefresh = true
                        captchaNonce = System.currentTimeMillis()
                    }
                    is StrawberryAuthRepo.AuthResult.FormError -> {
                        errorMessage = result.message
                        preserveErrorOnRefresh = true
                        captchaNonce = System.currentTimeMillis()
                    }
                    is StrawberryAuthRepo.AuthResult.NetworkError -> {
                        errorMessage = result.throwable.message ?: applicationContext.getString(R.string.strawberry_network_error)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.strawberry_log_in_to_strawberry)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.strawberry_sign_in_with_your_strawberry_username),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                state = rememberSyncedTextFieldState(username, { username = it }),
                label = { Text(stringResource(R.string.username)) },
                modifier = Modifier.fillMaxWidth(),
                lineLimits = TextFieldLineLimits.SingleLine,
                enabled = !submitting,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            OutlinedSecureTextField(
                state = rememberSyncedTextFieldState(password, { password = it }),
                label = { Text(stringResource(R.string.password)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !submitting,
                textObfuscationMode = TextObfuscationMode.Hidden,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
            )

            if (captchaRequired) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.strawberry_captcha),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { captchaNonce = System.currentTimeMillis() }) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.strawberry_refresh_captcha))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp, max = 120.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (captchaLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else if (challenge == null) {
                        StrawberryCaptchaImage(bytes = null)
                    } else {
                        StrawberryCaptchaImage(
                            bytes = challenge!!.captchaImage,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                OutlinedTextField(
                    state = rememberSyncedTextFieldState(captchaAnswer, { captchaAnswer = it }),
                    label = { Text(stringResource(R.string.strawberry_captcha_answer)) },
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    enabled = !submitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { doLogin() },
                )
            }

            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Button(
                onClick = { doLogin() },
                enabled = !submitting && !captchaLoading && challenge != null &&
                        username.isNotBlank() && password.isNotBlank() &&
                        (captchaAnswer.isNotBlank() || !captchaRequired),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(16.dp),
                        strokeWidth = 2.dp,
                    )
                }
                Text(stringResource(R.string.site_log_in))
            }

            TextButton(
                onClick = onOpenRegister,
                enabled = !submitting,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(stringResource(R.string.strawberry_no_account_yet_sign_up))
            }

            if (StrawberryCookieManager.instance().hasCookies) {
                Text(
                    text = stringResource(R.string.strawberry_you_already_have_cookies_saved_logging),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
