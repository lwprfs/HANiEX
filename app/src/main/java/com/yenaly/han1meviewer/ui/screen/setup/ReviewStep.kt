package com.yenaly.han1meviewer.ui.screen.setup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.UiDensity
import com.yenaly.han1meviewer.UiStyle
import com.yenaly.han1meviewer.logic.setup.AppLockTimeout
import com.yenaly.han1meviewer.logic.setup.SetupStep
import com.yenaly.han1meviewer.ui.component.DefaultSiteSwitchOptions
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset

/** Step 7: everything in one list; each row jumps back to its step. Nothing is saved yet. */
@Composable
fun ReviewStep(vm: SetupViewModel) {
    val context = LocalContext.current
    val sites = DefaultSiteSwitchOptions
    val defaultName = sites.firstOrNull { it.siteType == vm.website.defaultSite }?.name.orEmpty()

    val backup = when (val b = vm.backupState) {
        is BackupUiState.Restored -> stringResource(R.string.setup_review_backup_restored, b.categoryCount)
        else -> stringResource(R.string.setup_review_none)
    }
    val storage = if (vm.storage.useCustom && vm.storage.treeUri != null)
        vm.folderDisplayName(context, vm.storage.treeUri!!)
    else stringResource(R.string.setup_storage_default)

    val a = vm.appearance
    val themeLabel = stringResource(
        when (a.darkMode) {
            "always_on" -> R.string.setup_theme_dark
            "always_off" -> R.string.setup_theme_light
            else -> R.string.setup_theme_system
        }
    )
    val styleLabel = stringResource(
        when (a.uiStyle) {
            UiStyle.DEFAULT -> R.string.setup_style_default
            UiStyle.MODERN -> R.string.setup_style_modern
            UiStyle.MINIMAL -> R.string.setup_style_minimal
        }
    )
    val densityLabel = stringResource(
        when (a.uiDensity) {
            UiDensity.COMPACT -> R.string.setup_density_compact
            UiDensity.COMFORTABLE -> R.string.setup_density_comfortable
            UiDensity.SPACIOUS -> R.string.setup_density_spacious
        }
    )
    val appearance = listOf(
        themeLabel,
        stringResource(ThemeColorPreset.fromKey(a.themeColor).displayNameRes),
        styleLabel,
        stringResource(a.fontScale.displayNameRes),
        densityLabel,
    ).joinToString(" · ")

    val s = vm.security
    val securityParts = buildList {
        if (s.appLock) add(
            if (s.lockTimeoutSeconds == AppLockTimeout.ON_START_ONLY) context.getString(R.string.setup_review_lock)
            else context.getString(R.string.setup_review_lock_after, s.lockTimeoutSeconds / 60)
        )
        if (s.screenshotProtection) add(context.getString(R.string.setup_review_shots))
        if (!s.launcherAlias.endsWith("LauncherAliasDefault")) add(context.getString(R.string.setup_review_icon))
    }
    val security = if (securityParts.isEmpty()) stringResource(R.string.setup_review_none)
    else securityParts.joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SetupHeading(
            title = stringResource(R.string.setup_review_title),
            subtitle = stringResource(R.string.setup_review_subtitle),
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column {
                ReviewRow(stringResource(R.string.setup_step_backup), backup) { vm.goTo(SetupStep.BACKUP) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ReviewRow(
                    stringResource(R.string.setup_step_websites),
                    stringResource(R.string.setup_review_sites, vm.enabledSiteCount, vm.allSites.size, defaultName),
                ) { vm.goTo(SetupStep.WEBSITES) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ReviewRow(stringResource(R.string.setup_step_storage), storage) { vm.goTo(SetupStep.STORAGE) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ReviewRow(stringResource(R.string.setup_step_appearance), appearance) { vm.goTo(SetupStep.APPEARANCE) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ReviewRow(stringResource(R.string.setup_step_security), security) { vm.goTo(SetupStep.SECURITY) }
            }
        }
        SetupNote(stringResource(R.string.setup_review_later))
    }
}

@Composable
private fun ReviewRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.setup_review_edit),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}
