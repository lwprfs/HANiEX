package com.yenaly.han1meviewer.ui.screen.setup

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.DefaultSiteSwitchOptions
import com.yenaly.han1meviewer.ui.component.SiteCategoryHeader
import com.yenaly.han1meviewer.ui.component.SiteSwitchOption
import com.yenaly.han1meviewer.ui.component.groupSitesByCategory

/** Step 3: choose which websites stay available and which one opens first. */
@Composable
fun WebsitesStep(vm: SetupViewModel, showMessage: (String) -> Unit) {
    val atLeastOne = stringResource(R.string.setup_sites_min_one)
    val draft = vm.website
    val groups = remember { groupSitesByCategory() }
    val defaultName = DefaultSiteSwitchOptions.firstOrNull { it.siteType == draft.defaultSite }?.name.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SetupHeading(
            title = stringResource(R.string.setup_sites_title),
            subtitle = stringResource(R.string.setup_sites_subtitle),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.setup_sites_count, vm.enabledSiteCount, vm.allSites.size),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            TextButton(onClick = vm::selectAllSites) { Text(stringResource(R.string.setup_select_all)) }
            TextButton(onClick = vm::deselectAllSites) { Text(stringResource(R.string.setup_select_none)) }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 92.dp),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            groups.forEach { group ->
                item(
                    key = "header_${group.category.name}",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    SiteCategoryHeader(
                        category = group.category,
                        enabledCount = group.options.count { it.siteType !in draft.disabled },
                        total = group.options.size,
                    )
                }
                items(group.options, key = { it.siteType.name }) { option ->
                    val enabled = option.siteType !in draft.disabled
                    SiteTile(
                        option = option,
                        enabled = enabled,
                        isDefault = option.siteType == draft.defaultSite,
                        onToggle = {
                            if (!vm.setSiteEnabled(option.siteType, !enabled)) showMessage(atLeastOne)
                        },
                        onMakeDefault = { vm.setDefaultSite(option.siteType) },
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.setup_sites_default, defaultName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val GrayScale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
private fun SiteTile(
    option: SiteSwitchOption,
    enabled: Boolean,
    isDefault: Boolean,
    onToggle: () -> Unit,
    onMakeDefault: () -> Unit,
) {
    val borderColor by animateColorAsState(
        if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "tileBorder",
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .border(BorderStroke(if (enabled) 1.5.dp else 1.dp, borderColor), MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onToggle),
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (enabled) 1f else 0.4f)
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val logo = option.logoRes
                if (logo != null) {
                    Image(
                        painter = painterResource(logo),
                        contentDescription = null,
                        colorFilter = if (enabled) null else GrayScale,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, option.accentColor, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text(option.name.take(1), color = option.accentColor) }
                }
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            if (enabled) {
                Icon(
                    imageVector = if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(R.string.setup_sites_make_default),
                    tint = if (isDefault) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMakeDefault)
                        .padding(3.dp),
                )
            } else {
                Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(14.dp))
            }
        }
    }
}
