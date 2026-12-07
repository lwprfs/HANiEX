package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.browse

import com.yenaly.han1meviewer.ui.component.rememberTermPins
import com.yenaly.han1meviewer.ui.component.PinnedBadge
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@Composable
fun BlinkgirlBrowseScreen(
    onBack: () -> Unit,
    onNavigateToCategory: (url: String, title: String) -> Unit,
    viewModel: BlinkgirlBrowseViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var groupKey by rememberSaveable { mutableStateOf(BlinkgirlConstants.CategoryGroup.CHINESE.key) }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.blinkgirl_drawer_categories), maxLines = 1) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> SiteLoadingContent()
                state.error != null -> SiteErrorContent(
                    message = state.error.orEmpty(),
                    onRetry = { viewModel.load() },
                )
                else -> {
                    val groups = BlinkgirlConstants.CategoryGroup.entries
                        .filter { g -> state.categories.any { it.group == g } }
                    val group = groups.firstOrNull { it.key == groupKey } ?: groups.first()
                    val pins = rememberTermPins("Blinkgirl:categories:${group.key}")
                    val items = pins.order(
                        state.categories
                            .filter { it.group == group && it.count > 0 }
                            .sortedByDescending { it.count },
                    ) { it.url }
                    Column(Modifier.fillMaxSize()) {
                        SiteChipRow(
                            options = groups,
                            selected = group,
                            label = { it.title },
                            onSelect = { groupKey = it.key },
                            key = { it.key },
                            horizontalPadding = 12.dp,
                        )
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                            ),
                        ) {
                            items(items, key = { it.url }) { cat ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { onNavigateToCategory(cat.url, cat.name) },
                                            onLongClick = { pins.toggle(cat.url) },
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (pins.isPinned(cat.url)) {
                                        PinnedBadge(Modifier.padding(end = 8.dp))
                                    }
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = cat.count.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}
