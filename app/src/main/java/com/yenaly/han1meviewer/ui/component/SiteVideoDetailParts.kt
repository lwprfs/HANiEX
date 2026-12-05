package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * General video-page building blocks (Hanime1 style) shared by every site so that all
 * video / post detail pages follow the same order:
 *
 *  1. [SiteVideoTitle]
 *  2. [SiteVideoMetaRow]  (like %, views, date, duration)
 *  3. description in a box  -> [ExpandableRichText]
 *  4. check-in / favourite / download actions  -> SiteVideoActionBar
 *  5. [SiteVideoInfoBox]  (makers, series, studios, models ...)
 *  6. [SiteVideoTags]  (expandable tag chips, no box)
 *  7. related videos
 */
@Composable
fun SiteVideoTitle(
    title: String,
    modifier: Modifier = Modifier,
    secondaryTitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    if (title.isBlank() && secondaryTitle.isNullOrBlank()) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (title.isNotBlank()) {
            Row(verticalAlignment = Alignment.Top) {
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                trailing?.invoke()
            }
        }
        if (!secondaryTitle.isNullOrBlank() && secondaryTitle != title) {
            SelectionContainer {
                Text(
                    text = secondaryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Hanime style meta row: optional like pill (thumb + "98% (1.2k)"), then views / date /
 * duration with a small icon each. Blank values are skipped; the row is hidden when empty.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiteVideoMetaRow(
    modifier: Modifier = Modifier,
    likeText: String? = null,
    views: String? = null,
    date: String? = null,
    duration: String? = null,
    extras: List<Pair<ImageVector, String>> = emptyList(),
    leading: (@Composable () -> Unit)? = null,
) {
    val hasLeading = leading != null
    val hasLike = !likeText.isNullOrBlank()
    val hasViews = !views.isNullOrBlank()
    val hasDate = !date.isNullOrBlank()
    val hasDuration = !duration.isNullOrBlank()
    val visibleExtras = extras.filter { it.second.isNotBlank() }
    if (!hasLeading && !hasLike && !hasViews && !hasDate && !hasDuration && visibleExtras.isEmpty()) return

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        leading?.invoke()
        if (hasLike) SiteVideoLikePill(text = likeText.orEmpty())
        if (hasViews) {
            SiteVideoMetaItem(icon = Icons.Rounded.PlayArrow, iconSize = 16, text = views.orEmpty())
        }
        if (hasDate) {
            SiteVideoMetaItem(icon = Icons.Rounded.Schedule, iconSize = 14, text = date.orEmpty())
        }
        if (hasDuration) {
            SiteVideoMetaItem(icon = Icons.Rounded.Timer, iconSize = 14, text = duration.orEmpty())
        }
        visibleExtras.forEach { (icon, text) ->
            SiteVideoMetaItem(icon = icon, iconSize = 14, text = text)
        }
    }
}

/**
 * Hanime style like / dislike pill for sites that support voting:
 * [thumb up] 98% (1.2k) | [thumb down]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SiteVideoRatingButtons(
    text: String,
    liked: Boolean,
    disliked: Boolean,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val likeContent by animateColorAsState(
        targetValue = if (liked) scheme.primary else scheme.onSurfaceVariant,
        label = "SiteLikeColor",
    )
    val likeContainer by animateColorAsState(
        targetValue = if (liked) scheme.primaryContainer.copy(alpha = 0.5f)
        else scheme.surfaceContainerHigh.copy(alpha = 0.72f),
        label = "SiteLikeContainer",
    )
    val dislikeContent by animateColorAsState(
        targetValue = if (disliked) scheme.error else scheme.onSurfaceVariant,
        label = "SiteDislikeColor",
    )
    val dislikeContainer by animateColorAsState(
        targetValue = if (disliked) scheme.errorContainer.copy(alpha = 0.5f)
        else scheme.surfaceContainerHigh.copy(alpha = 0.72f),
        label = "SiteDislikeContainer",
    )
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                .background(likeContainer)
                .combinedClickable(enabled = enabled, onClick = onLike)
                .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = likeContent,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = likeContent,
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(32.dp)
                .background(scheme.outlineVariant.copy(alpha = 0.5f)),
        )
        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 32.dp)
                .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                .background(dislikeContainer)
                .combinedClickable(enabled = enabled, onClick = onDislike),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = dislikeContent,
            )
        }
    }
}

@Composable
private fun SiteVideoLikePill(text: String) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.ThumbUp,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SiteVideoMetaItem(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    iconSize: Int = 14,
) {
    Row(
        modifier = modifier.height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(iconSize.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One labelled line of a [SiteVideoInfoBox] holding one or more clickable chips. */
data class SiteInfoRow(
    val label: String,
    val values: List<SiteInfoValue>,
)

data class SiteInfoValue(
    val text: String,
    val onClick: (() -> Unit)? = null,
    val onLongClick: (() -> Unit)? = null,
    /** null = plain chip; true/false = pinnable chip (long press toggles the pin). */
    val pinned: Boolean? = null,
    /** Replaces the default chip (e.g. a model chip with an avatar). */
    val customChip: (@Composable () -> Unit)? = null,
)

/**
 * "Makers / series / studios / models" box (MissAV style): a single tonal card with one
 * row per label, each holding coloured chips. Hidden when there is nothing to show.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SiteVideoInfoBox(
    rows: List<SiteInfoRow>,
    modifier: Modifier = Modifier,
) {
    val visible = rows
        .map { row -> row.copy(values = row.values.filter { it.text.isNotBlank() }) }
        .filter { it.label.isNotBlank() && it.values.isNotEmpty() }
    if (visible.isEmpty()) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            visible.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(modifier = Modifier.height(32.dp), contentAlignment = Alignment.CenterStart) {
                        Text(
                            text = row.label,
                            modifier = Modifier.widthIn(min = 72.dp, max = 96.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.values.forEach { value ->
                            if (value.customChip != null) {
                                value.customChip.invoke()
                            } else if (value.pinned != null) {
                                PinnableChip(
                                    label = value.text,
                                    pinned = value.pinned,
                                    onClick = { value.onClick?.invoke() },
                                    onLongClick = { value.onLongClick?.invoke() },
                                )
                            } else {
                                ColorfulTagChip(
                                    text = value.text,
                                    onClick = value.onClick,
                                    onLongClick = value.onLongClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Expandable tag chips (Hanime style, no surrounding box). [onTagClick] receives the tag
 * text; callers that need extra data (paths, ids) look it up from the text.
 */
@Composable
fun SiteVideoTags(
    tags: List<String>,
    modifier: Modifier = Modifier,
    onTagClick: ((String) -> Unit)? = null,
    onTagLongClick: ((String) -> Unit)? = null,
    pinnedTags: Set<String> = emptySet(),
) {
    val distinct = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (distinct.isEmpty()) return
    TagChipGroup(
        tags = distinct,
        collapsible = true,
        collapsedMaxLines = 2,
        modifier = modifier.fillMaxWidth(),
        onTagClick = onTagClick,
        onTagLongClick = onTagLongClick,
        pinnedTags = pinnedTags,
    )
}
