package com.yenaly.han1meviewer.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.BorderStroke
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.local.PinnedTermStore

@Immutable
class TermPins internal constructor(
    private val scope: String,
    val pinnedKeys: List<String>,
    private val onToggle: (String) -> Unit,
) {
    fun isPinned(key: String): Boolean = key in pinnedKeys

    fun toggle(key: String) = onToggle(key)

    fun <T> order(items: List<T>, key: (T) -> String): List<T> {
        if (pinnedKeys.isEmpty() || items.isEmpty()) return items
        val rank = HashMap<String, Int>(pinnedKeys.size * 2)
        pinnedKeys.forEachIndexed { index, k -> rank[k] = index }
        val pinned = ArrayList<T>()
        val rest = ArrayList<T>(items.size)
        for (item in items) {
            if (key(item) in rank) pinned.add(item) else rest.add(item)
        }
        if (pinned.isEmpty()) return items
        pinned.sortBy { rank[key(it)] ?: Int.MAX_VALUE }
        return pinned + rest
    }
}

@Composable
fun rememberTermPins(scope: String): TermPins {
    val all by PinnedTermStore.instance().pins.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val keys = all[scope].orEmpty()
    return remember(scope, keys) {
        TermPins(scope, keys) { key ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val pinned = PinnedTermStore.instance().toggle(scope, key)
            Toast.makeText(
                context,
                context.getString(if (pinned) R.string.term_pinned else R.string.term_unpinned),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}

@Composable
fun PinnedBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Filled.PushPin,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f))
            .padding(4.dp)
            .size(14.dp),
    )
}

@Composable
fun PinnableChip(
    label: String,
    pinned: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val tint = tagColorsFor(label.substringBefore(" · "))
    Surface(
        modifier = modifier
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = if (pinned) MaterialTheme.colorScheme.primaryContainer else tint.container,
        contentColor = if (pinned) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            tint.content
        },
        border = if (pinned) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pinned) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp).size(14.dp),
                )
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
