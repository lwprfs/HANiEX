package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

/** Index of the tags the site publishes on its /tags/ page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BestBondageVideosTagsScreen(
    onBack: () -> Unit,
    onOpenTag: (title: String, path: String) -> Unit,
) {
    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.bestbondagevideos_tags_title)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        FlowRow(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BestBondageVideosConstants.TAGS.forEach { tag ->
                AssistChip(
                    onClick = { onOpenTag(tag.title, tag.path) },
                    label = { Text(tag.title) },
                )
            }
        }
    }
}
