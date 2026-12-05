package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.images

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsFeedSource
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsChoiceRow
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsFeedContent
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsSearchOrders
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

/** Browse RedGifs image posts (trending feed, images only) with the usual order chips. */
@Composable
fun RedGifsImagesScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
) {
    var order by rememberSaveable { mutableStateOf(RedGifsSearchOrders.first().key) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.redgifs_tab_images)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            RedGifsChoiceRow(RedGifsSearchOrders, order, onSelect = { order = it })
            key(order) {
                RedGifsFeedContent(
                    source = RedGifsFeedSource.Trending,
                    onLogin = onLogin,
                    images = true,
                    order = order,
                )
            }
        }
    }
}
