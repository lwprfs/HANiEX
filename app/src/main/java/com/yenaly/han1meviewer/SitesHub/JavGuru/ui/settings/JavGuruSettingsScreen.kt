package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.settings

import com.yenaly.han1meviewer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.home.MissAvSubtitleSettingsRepo
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruSettings
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import com.yenaly.han1meviewer.ui.component.SettingChoiceDialogItem
import com.yenaly.han1meviewer.ui.component.SettingActionItem
import com.yenaly.han1meviewer.ui.component.SettingHintText
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingRadioItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.PawSwitch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JavGuruSettingsScreen(onBack: () -> Unit) {
    var quality by remember { mutableStateOf(JavGuruSettings.preferredQuality) }
    var fallback by remember { mutableStateOf(JavGuruSettings.autoFallback) }
    var cookiesCleared by remember { mutableStateOf(false) }
    var subSource by remember { mutableStateOf(JavGuruSettings.subtitleSource) }
    var subLanguage by remember { mutableStateOf(JavGuruSettings.subtitleLanguage) }
    var subTranslate by remember { mutableStateOf(JavGuruSettings.subtitleTranslate) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.javguru_subtitle_language)) },
            text = {
                LazyColumn {
                    items(MissAvSubtitleSettingsRepo.subtitleCatLanguages, key = { it.code }) { lang ->
                        RadioRow(
                            title = lang.label,
                            selected = subLanguage == lang.code,
                            onClick = {
                                subLanguage = lang.code
                                JavGuruSettings.subtitleLanguage = lang.code
                                showLanguageDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.site_settings_2, "JavGuru")) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                SettingChoiceDialogItem(
                    title = stringResource(R.string.javguru_pref_quality),
                    dialogMessage = stringResource(R.string.javguru_pref_quality_hint),
                    options = JavGuruConstants.QUALITIES.map { it to it },
                    selectedValue = quality,
                    onSelect = {
                        quality = it
                        JavGuruSettings.preferredQuality = it
                    },
                )
            }

            item {
                SwitchRow(
                    title = stringResource(R.string.javguru_auto_fallback),
                    subtitle = stringResource(R.string.javguru_auto_fallback_summary),
                    checked = fallback,
                    onChange = {
                        fallback = it
                        JavGuruSettings.autoFallback = it
                    },
                )
            }

            item { SectionHeader(stringResource(R.string.javguru_subtitles)) }
            item {
                HintText(
                    stringResource(R.string.javguru_subtitles_hint)
                )
            }
            MissAvSubtitleSettingsRepo.sources.forEach { source ->
                item(key = "subsource_${source.value}") {
                    Column {
                        RadioRow(
                            title = source.label,
                            selected = subSource == source.value,
                            onClick = {
                                subSource = source.value
                                JavGuruSettings.subtitleSource = source.value
                            },
                        )
                        HintText(source.description)
                    }
                }
            }
            if (subSource == MissAvSubtitleSettingsRepo.SOURCE_SUBTITLECAT) {
                item(key = "sublang") {
                    SettingNavigationItem(
                        title = stringResource(R.string.javguru_subtitle_language),
                        valueText = MissAvSubtitleSettingsRepo.languageName(subLanguage),
                        onClick = { showLanguageDialog = true },
                    )
                }
                item(key = "subtranslate") {
                    SwitchRow(
                        title = stringResource(R.string.javguru_subtitle_translate),
                        subtitle = stringResource(R.string.javguru_subtitle_translate_summary),
                        checked = subTranslate,
                        onChange = {
                            subTranslate = it
                            JavGuruSettings.subtitleTranslate = it
                        },
                    )
                }
            }

            item { SectionHeader(stringResource(R.string.javguru_troubleshooting)) }
            item {
                SettingNavigationItem(
                    title = if (cookiesCleared) stringResource(R.string.javguru_cf_cleared)
                    else stringResource(R.string.javguru_cf_clear),
                    icon = Icons.Filled.CleaningServices,
                    onClick = {
                        JavGuruNetwork.get().clearCookies()
                        cookiesCleared = true
                    },
                )
            }
            item {
                SettingNavigationItem(
                    title = stringResource(R.string.javguru_reset_defaults),
                    icon = Icons.Filled.Restore,
                    onClick = {
                        JavGuruSettings.resetToDefaults()
                        quality = JavGuruSettings.preferredQuality
                        fallback = JavGuruSettings.autoFallback
                        subSource = JavGuruSettings.subtitleSource
                        subLanguage = JavGuruSettings.subtitleLanguage
                        subTranslate = JavGuruSettings.subtitleTranslate
                    },
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    SettingSectionHeader(text)
}

@Composable
private fun HintText(text: String) {
    SettingHintText(text)
}

@Composable
private fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit) {
    SettingRadioItem(title = title, selected = selected, onClick = onClick)
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingSwitchItem(
        title = title,
        summary = subtitle,
        checked = checked,
        onCheckedChange = onChange,
    )
}
