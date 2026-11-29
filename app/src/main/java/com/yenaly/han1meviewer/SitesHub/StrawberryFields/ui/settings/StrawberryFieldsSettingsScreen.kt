package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsSettings
import com.yenaly.han1meviewer.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import com.yenaly.han1meviewer.ui.component.SettingChoiceDialogItem
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberryFieldsSettingsScreen(onBack: () -> Unit) {
    var columns by remember { mutableIntStateOf(StrawberryFieldsSettings.photoColumns) }
    var tapFlip by remember { mutableStateOf(StrawberryFieldsSettings.viewerTapToFlip) }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.site_settings_2, "Strawberry Fields")) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                SettingChoiceDialogItem(
                    title = stringResource(R.string.strawberryfields_photo_columns),
                    dialogMessage = stringResource(R.string.strawberryfields_photo_columns_hint),
                    options = StrawberryFieldsConstants.PHOTO_COLUMN_OPTIONS.map { it.toString() to it.toString() },
                    selectedValue = columns.toString(),
                    onSelect = { picked ->
                        picked.toIntOrNull()?.let {
                            columns = it
                            StrawberryFieldsSettings.photoColumns = it
                        }
                    },
                )
            }
            item {
                SwitchRow(
                    stringResource(R.string.strawberryfields_viewer_tap),
                    stringResource(R.string.strawberryfields_viewer_tap_summary),
                    tapFlip,
                ) {
                    tapFlip = it
                    StrawberryFieldsSettings.viewerTapToFlip = it
                }
            }

            item {
                SettingNavigationItem(
                    title = stringResource(R.string.strawberryfields_reset_defaults),
                    icon = Icons.Filled.Restore,
                    onClick = {
                        StrawberryFieldsSettings.resetToDefaults()
                        columns = StrawberryFieldsSettings.photoColumns
                        tapFlip = StrawberryFieldsSettings.viewerTapToFlip
                    },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingSwitchItem(
        title = title,
        summary = subtitle,
        checked = checked,
        onCheckedChange = onChange,
    )
}
