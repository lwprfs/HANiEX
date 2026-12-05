package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.social.SocialTabRow

enum class RedGifsMedia(val titleRes: Int) {
    GIFS(R.string.redgifs_search_gifs),
    IMAGES(R.string.redgifs_tab_images),
}

data class RedGifsChoice(val key: String, val titleRes: Int)

val RedGifsHomeOrders = listOf(
    RedGifsChoice("trending", R.string.redgifs_order_trending),
    RedGifsChoice("top7", R.string.redgifs_order_top_week),
    RedGifsChoice("top28", R.string.redgifs_order_top_month),
)

val RedGifsSearchOrders = listOf(
    RedGifsChoice("trending", R.string.redgifs_order_trending),
    RedGifsChoice("top7", R.string.redgifs_order_top_week),
    RedGifsChoice("top28", R.string.redgifs_order_top_month),
    RedGifsChoice("latest", R.string.redgifs_order_new),
)

val RedGifsCreatorFeedOrders = listOf(
    RedGifsChoice("new", R.string.redgifs_order_new),
    RedGifsChoice("trending", R.string.redgifs_order_trending),
    RedGifsChoice("top7", R.string.redgifs_order_top_week),
    RedGifsChoice("top28", R.string.redgifs_order_top_month),
)

val RedGifsNicheOrders = listOf(
    RedGifsChoice("hot", R.string.redgifs_order_hot),
    RedGifsChoice("latest", R.string.redgifs_order_new),
    RedGifsChoice("top", R.string.redgifs_order_top),
)

val RedGifsForYouSources = listOf(
    RedGifsChoice("all", R.string.redgifs_all),
    RedGifsChoice("niches", R.string.redgifs_niches),
    RedGifsChoice("creators", R.string.redgifs_creators),
)

val RedGifsNicheListOrders = listOf(
    RedGifsChoice("subscribers", R.string.redgifs_sort_subscribers),
    RedGifsChoice("posts", R.string.redgifs_sort_posts),
    RedGifsChoice("alphabetical_asc", R.string.redgifs_sort_az),
    RedGifsChoice("alphabetical_desc", R.string.redgifs_sort_za),
)

@Composable
fun RedGifsMediaTabs(
    media: RedGifsMedia,
    onSelect: (RedGifsMedia) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = RedGifsMedia.entries.map { stringResource(it.titleRes) }
    SocialTabRow(
        labels = labels,
        selectedIndex = media.ordinal,
        onSelect = { onSelect(RedGifsMedia.entries[it]) },
        modifier = modifier,
        showSingle = true,
    )
}

@Composable
fun RedGifsChoiceRow(
    options: List<RedGifsChoice>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    SiteChipRow(
        options = options,
        selected = options.firstOrNull { it.key == selectedKey } ?: options.first(),
        label = { context.getString(it.titleRes) },
        onSelect = { onSelect(it.key) },
        modifier = modifier,
        key = { it.key },
    )
}
