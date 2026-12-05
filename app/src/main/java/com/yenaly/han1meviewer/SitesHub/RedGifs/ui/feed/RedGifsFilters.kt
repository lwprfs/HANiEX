package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsFeedSource
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsRepo
import com.yenaly.han1meviewer.ui.component.ColorfulTagChip
import com.yenaly.han1meviewer.ui.component.TagColors
import com.yenaly.han1meviewer.ui.component.tagColorsFor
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

/** Whether [source] has any image posts. Stays false until the check finishes, so empty Images tabs never show. */
@Composable
fun rememberHasImages(source: RedGifsFeedSource, vararg keys: Any?): Boolean {
    var has by remember(source, *keys) { mutableStateOf(false) }
    LaunchedEffect(source, *keys) { has = RedGifsRepo.hasImages(source) }
    return has
}

private const val TAG_COLLAPSED_COUNT = 8

/**
 * Colored, multi-select tag filter that collapses to a few chips and expands on demand.
 * Selected tags are drawn with inverted colors.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RedGifsTagFilter(
    tags: List<String>,
    selected: List<String>,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tags.isEmpty()) return
    var expanded by rememberSaveable(tags) { mutableStateOf(false) }
    val visible = if (expanded) tags else {
        // Keep selected tags visible even when collapsed.
        (tags.take(TAG_COLLAPSED_COUNT) + selected.filter { it in tags }).distinct()
    }
    val hidden = tags.size - visible.size
    FlowRow(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (selected.isNotEmpty()) {
            Text(
                text = stringResource(R.string.redgifs_clear_tags),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClear)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        visible.forEach { tag ->
            val base = tagColorsFor(tag)
            val isSelected = tag in selected
            ColorfulTagChip(
                text = if (isSelected) "\u2713 $tag" else tag,
                colors = if (isSelected) TagColors(container = base.content, content = base.container) else base,
                onClick = { onToggle(tag) },
            )
        }
        if (tags.size > TAG_COLLAPSED_COUNT && (expanded || hidden > 0)) {
            Text(
                text = if (expanded) stringResource(R.string.collapse) else "+$hidden",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
