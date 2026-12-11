package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteSwitchLayout
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.DefaultSiteSwitchOptions
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.component.SiteCategoryBadge
import com.yenaly.han1meviewer.ui.component.SiteCategoryGroup
import com.yenaly.han1meviewer.ui.component.SiteOptionLogo
import com.yenaly.han1meviewer.ui.component.SiteSwitchOption
import com.yenaly.han1meviewer.ui.component.groupSitesByCategory

@Composable
fun SiteVisibilitySettings() {
    var disabled by remember { mutableStateOf(Preferences.disabledSites) }
    var showDialog by remember { mutableStateOf(false) }
    val total = DefaultSiteSwitchOptions.size
    val enabledCount = DefaultSiteSwitchOptions.count { it.siteType !in disabled }

    SettingNavigationItem(
        title = stringResource(R.string.site_visibility_title),
        summary = stringResource(R.string.site_visibility_summary),
        valueText = "$enabledCount/$total",
        iconRes = R.drawable.ic_settings_apps_24,
        onClick = {
            disabled = Preferences.disabledSites
            showDialog = true
        },
    )

    if (showDialog) {
        SiteVisibilityDialog(
            disabled = disabled,
            onDisabledChange = { disabled = it },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
fun SiteSwitchLayoutSetting() {
    var layout by remember { mutableStateOf(Preferences.siteSwitchLayout) }
    var showDialog by remember { mutableStateOf(false) }

    SettingNavigationItem(
        title = stringResource(R.string.site_switch_layout_title),
        summary = stringResource(R.string.site_switch_layout_summary),
        valueText = stringResource(layout.labelRes()),
        iconRes = if (layout == SiteSwitchLayout.GRID) R.drawable.ic_settings_grid_view_24
        else R.drawable.ic_settings_list_24,
        onClick = { showDialog = true },
    )

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.site_switch_layout_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SiteSwitchLayout.entries.forEach { option ->
                        LayoutOptionCard(
                            icon = if (option == SiteSwitchLayout.GRID) Icons.Filled.GridView
                            else Icons.AutoMirrored.Filled.ViewList,
                            title = stringResource(option.labelRes()),
                            summary = stringResource(
                                if (option == SiteSwitchLayout.GRID) R.string.site_switch_layout_grid_summary
                                else R.string.site_switch_layout_list_summary
                            ),
                            selected = option == layout,
                            onClick = {
                                Preferences.siteSwitchLayout = option
                                layout = option
                                showDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun SiteSwitchLayout.labelRes(): Int = when (this) {
    SiteSwitchLayout.GRID -> R.string.site_switch_layout_grid
    SiteSwitchLayout.LIST -> R.string.site_switch_layout_list
}

@Composable
private fun LayoutOptionCard(
    icon: ImageVector,
    title: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}

@Composable
fun SiteSwitchConfirmSetting() {
    var enabled by remember { mutableStateOf(Preferences.confirmSiteSwitch) }
    SettingSwitchItem(
        title = stringResource(R.string.site_switch_confirm_title),
        summary = stringResource(R.string.site_switch_confirm_summary),
        checked = enabled,
        iconRes = R.drawable.ic_settings_apps_24,
        onCheckedChange = {
            Preferences.confirmSiteSwitch = it
            enabled = it
        },
    )
}

/**
 * "Available sites": first shows only the categories (badge, logos preview, shown count);
 * tapping one opens that category's sites with their logos and on/off switches.
 */
@Composable
private fun SiteVisibilityDialog(
    disabled: Set<SiteType>,
    onDisabledChange: (Set<SiteType>) -> Unit,
    onDismiss: () -> Unit,
) {
    val currentSiteMessage = stringResource(R.string.site_visibility_current_site)
    val groups = remember { groupSitesByCategory() }
    var selected by remember { mutableStateOf<SiteCategory?>(null) }
    val openGroup = groups.firstOrNull { it.category == selected }

    val setEnabled: (SiteSwitchOption, Boolean) -> Boolean = { option, on ->
        val ok = Preferences.setSiteEnabled(option.siteType, on)
        onDisabledChange(Preferences.disabledSites)
        ok
    }

    val backButton: (@Composable () -> Unit)? = if (openGroup != null) {
        @Composable { TextButton(onClick = { selected = null }) { Text(stringResource(R.string.back)) } }
    } else null

    AlertDialog(
        onDismissRequest = { if (selected != null) selected = null else onDismiss() },
        title = {
            if (openGroup == null) {
                Column {
                    Text(stringResource(R.string.site_visibility_title))
                    Text(
                        text = stringResource(R.string.site_visibility_choose_category),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selected = null }, modifier = Modifier.offset(x = (-12).dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                    SiteCategoryBadge(openGroup.category, size = 30.dp, modifier = Modifier.offset(x = (-8).dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(openGroup.category.titleRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (openGroup == null) {
                    groups.forEach { group ->
                        CategoryCard(
                            group = group,
                            enabledCount = group.options.count { it.siteType !in disabled },
                            onClick = { selected = group.category },
                        )
                    }
                } else {
                    CategorySitesPage(
                        group = openGroup,
                        disabled = disabled,
                        onToggle = { option, on ->
                            if (!setEnabled(option, on)) {
                                GlobalToasts.show(currentSiteMessage, level = GlobalToasts.ToastLevel.WARNING)
                            }
                        },
                        onSetAll = { on ->
                            var blocked = false
                            openGroup.options.forEach { if (!setEnabled(it, on)) blocked = true }
                            if (blocked) {
                                GlobalToasts.show(currentSiteMessage, level = GlobalToasts.ToastLevel.WARNING)
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = backButton,
    )
}

@Composable
private fun CategoryCard(
    group: SiteCategoryGroup,
    enabledCount: Int,
    onClick: () -> Unit,
) {
    val total = group.options.size
    val accent = group.category.color
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SiteCategoryBadge(group.category, size = 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(group.category.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.site_visibility_shown_count, enabledCount, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabledCount == total) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.error,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoStack(group.options, modifier = Modifier.weight(1f))
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else enabledCount / total.toFloat() },
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.15f),
                )
            }
        }
    }
}

/** Overlapping row of site logos (max 6, then "+n"). */
@Composable
private fun LogoStack(
    options: List<SiteSwitchOption>,
    modifier: Modifier = Modifier,
) {
    val maxShown = 6
    val shown = options.take(maxShown)
    val extra = options.size - shown.size
    val step = 22.dp
    Box(modifier = modifier.heightIn(min = 30.dp)) {
        shown.forEachIndexed { i, option ->
            Box(
                modifier = Modifier
                    .offset(x = step * i)
                    .clip(RoundedCornerShape(9.dp))
                    .border(2.dp, MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(9.dp)),
            ) {
                SiteOptionLogo(option, boxSize = 30.dp, logoSize = 24.dp)
            }
        }
        if (extra > 0) {
            Surface(
                modifier = Modifier
                    .offset(x = step * shown.size + 4.dp)
                    .align(Alignment.CenterStart),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = "+$extra",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun CategorySitesPage(
    group: SiteCategoryGroup,
    disabled: Set<SiteType>,
    onToggle: (SiteSwitchOption, Boolean) -> Unit,
    onSetAll: (Boolean) -> Unit,
) {
    val hiddenSummary = stringResource(R.string.site_visibility_hidden)
    val enabledCount = group.options.count { it.siteType !in disabled }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.site_visibility_shown_count, enabledCount, group.options.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { onSetAll(true) }, enabled = enabledCount < group.options.size) {
            Text(stringResource(R.string.site_visibility_enable_all))
        }
        TextButton(onClick = { onSetAll(false) }, enabled = enabledCount > 0) {
            Text(stringResource(R.string.site_visibility_disable_all))
        }
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            group.options.forEachIndexed { i, option ->
                if (i > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 64.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
                val enabled = option.siteType !in disabled
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(option, !enabled) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.clip(RoundedCornerShape(11.dp))) {
                        SiteOptionLogo(option, boxSize = 42.dp, logoSize = 34.dp)
                        if (!enabled) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = option.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (enabled) option.description else hiddenSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { onToggle(option, it) })
                }
            }
        }
    }
}
