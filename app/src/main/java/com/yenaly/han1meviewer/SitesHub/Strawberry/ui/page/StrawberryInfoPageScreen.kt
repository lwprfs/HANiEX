package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.page

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryInfoPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryLink
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetworkRepo
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberryInfoPageScreen(
    title: String?,
    path: String,
    onBack: () -> Unit,
    onOpenLink: (StrawberryLink) -> Unit,
) {
    var state by remember(path) { mutableStateOf<WebsiteState<StrawberryInfoPage>>(WebsiteState.Loading) }
    var tick by remember(path) { mutableIntStateOf(0) }

    LaunchedEffect(path, tick) {
        StrawberryNetworkRepo.instance().getInfoPage(path).collect { state = it }
    }

    val shownTitle = title
        ?: (state as? WebsiteState.Success)?.info?.title
        ?: ""

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(shownTitle, maxLines = 1) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                is WebsiteState.Loading -> SiteLoadingContent()
                is WebsiteState.Error -> SiteErrorContent(
                    message = s.throwable.message ?: stringResource(R.string.site_failed),
                    onRetry = { tick++ },
                )
                is WebsiteState.Success -> {
                    val page = s.info
                    if (page.isEmpty) {
                        SiteEmptyContent(hint = stringResource(R.string.strawberry_empty_list))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(page.paragraphs.size, key = { "p$it" }) { i ->
                                Text(
                                    text = page.paragraphs[i],
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                            items(page.links, key = { it.url }) { link ->
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenLink(link) },
                                ) {
                                    Text(
                                        text = link.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
