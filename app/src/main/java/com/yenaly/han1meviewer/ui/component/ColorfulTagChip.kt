package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Container / content colour pair for a tag-like chip.
 */
@Immutable
data class TagColors(val container: Color, val content: Color)

private val TagHues = floatArrayOf(
    350f, 20f, 42f, 75f, 140f, 168f, 192f, 217f, 250f, 282f, 312f,
)

/**
 * Stable colour for [key]: the same tag / genre / maker gets the same colour on every screen and
 * every site, in both light and dark themes.
 */
@Composable
fun tagColorsFor(key: String): TagColors {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val normalized = key.trim().lowercase()
    return remember(normalized, dark) {
        val mixed = normalized.hashCode() * -1640531535
        val hue = TagHues[Math.floorMod(mixed ushr 16, TagHues.size)]
        if (dark) {
            TagColors(
                container = Color.hsl(hue, 0.32f, 0.26f),
                content = Color.hsl(hue, 0.80f, 0.86f),
            )
        } else {
            TagColors(
                container = Color.hsl(hue, 0.70f, 0.88f),
                content = Color.hsl(hue, 0.60f, 0.22f),
            )
        }
    }
}

/**
 * Colourful rounded tag chip (MissAV / Hanime style) for tags, genres, categories, makers,
 * studios, stars, creators etc. Colour is derived from [colorKey] (defaults to [text]).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ColorfulTagChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    colorKey: String = text,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    colors: TagColors = tagColorsFor(colorKey),
) {
    val shape = RoundedCornerShape(8.dp)
    val clickable = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickable),
        shape = shape,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = textStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
