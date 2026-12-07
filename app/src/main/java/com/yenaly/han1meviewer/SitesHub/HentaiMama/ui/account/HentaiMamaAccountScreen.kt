package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLibraryTab
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLoginMode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaSessionCheck
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAuth
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.login.rememberHentaiMamaLoginLauncher
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import kotlinx.coroutines.launch

@Composable
fun HentaiMamaAccountScreen(
    onBack: () -> Unit,
    onOpenLibrary: (HentaiMamaLibraryTab) -> Unit,
    viewModel: HentaiMamaLibraryViewModel = hiltViewModel(),
) {
    val auth by HentaiMamaAuth.instance().state.collectAsStateWithLifecycle()
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val launchLogin = rememberHentaiMamaLoginLauncher {
        if (it) viewModel.loadAccount(force = true)
    }
    val context = LocalContext.current
    val imageLoader = remember(context) { HentaiMamaImageLoader.get(context) }
    var busy by remember { mutableStateOf(false) }
    val expiredText = stringResource(R.string.hm_acc_session_expired)
    val signedOutText = stringResource(R.string.hm_acc_logout_done)

    LaunchedEffect(auth.loggedIn) {
        if (auth.loggedIn) {
            val check = HentaiMamaAuth.instance().refresh()
            if (check is HentaiMamaSessionCheck.LoggedOut) snackbar.showSnackbar(expiredText)
            else viewModel.loadAccount()
        }
    }
    LaunchedEffect(ui.sessionExpired) {
        if (ui.sessionExpired) snackbar.showSnackbar(expiredText)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.hm_acc_title)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!auth.loggedIn) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    HentaiMamaSignInPrompt(onOpen = { launchLogin(it) })
                }
                return@Column
            }

            val account = ui.account
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    ) {
                        val avatar = account?.avatarUrl?.ifBlank { null } ?: auth.avatarUrl.ifBlank { null }
                        if (avatar != null) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = null,
                                imageLoader = imageLoader,
                                modifier = Modifier.size(56.dp),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (account?.name ?: auth.userName).take(1).uppercase().ifBlank { "U" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(
                                R.string.hm_acc_signed_in_as,
                                (account?.name ?: auth.userName).ifBlank { "HentaiMama" },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        account?.email?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        account?.joined?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = stringResource(R.string.hm_acc_joined, it),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }

            AccountEntry(
                Icons.Default.Favorite,
                stringResource(R.string.hm_acc_fav_series) +
                    (account?.let { " (${it.favoriteSeries})" } ?: ""),
            ) { onOpenLibrary(HentaiMamaLibraryTab.SERIES) }
            AccountEntry(
                Icons.Default.VideoLibrary,
                stringResource(R.string.hm_acc_fav_episodes) +
                    (account?.let { " (${it.favoriteEpisodes})" } ?: ""),
            ) { onOpenLibrary(HentaiMamaLibraryTab.EPISODES) }
            AccountEntry(
                Icons.AutoMirrored.Filled.QueueMusic,
                stringResource(R.string.hm_acc_my_playlists),
            ) { onOpenLibrary(HentaiMamaLibraryTab.PLAYLISTS) }
            AccountEntry(
                Icons.Default.History,
                stringResource(R.string.hm_acc_cloud_history),
            ) { onOpenLibrary(HentaiMamaLibraryTab.HISTORY) }
            AccountEntry(
                Icons.Default.OpenInBrowser,
                stringResource(R.string.hm_acc_manage_on_site),
            ) { launchLogin(HentaiMamaLoginMode.ACCOUNT) }

            if (account != null) {
                PrivacyRow(
                    label = stringResource(R.string.hm_acc_series_public),
                    checked = account.seriesPublic,
                    onChange = { viewModel.setFavoritesPublic("series", it) },
                )
                PrivacyRow(
                    label = stringResource(R.string.hm_acc_episodes_public),
                    checked = account.episodesPublic,
                    onChange = { viewModel.setFavoritesPublic("episodes", it) },
                )
            }

            OutlinedButton(
                onClick = {
                    if (busy) return@OutlinedButton
                    busy = true
                    scope.launch {
                        HentaiMamaAuth.instance().logout()
                        busy = false
                        snackbar.showSnackbar(signedOutText)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Text(
                    text = stringResource(R.string.hm_acc_logout),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun PrivacyRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun AccountEntry(icon: ImageVector, title: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
