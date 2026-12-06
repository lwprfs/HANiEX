package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.yenaly.han1meviewer.HJson
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.search.SearchAppBar

/**
 * Per-site list of recent search texts, shown on every site's search page the same way
 * Hanime1 shows its "Recent searches".
 */
object SiteSearchHistory {

    private const val MAX_ENTRIES = 30

    private fun key(site: SiteType) = "site_search_history_${site.name.lowercase()}"

    fun load(site: SiteType): List<String> {
        val raw = Preferences.preferenceSp.getString(key(site), null)
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { HJson.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
    }

    fun push(site: SiteType, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val updated = buildList {
            add(q)
            addAll(load(site).filterNot { it.equals(q, ignoreCase = true) })
        }.take(MAX_ENTRIES)
        save(site, updated)
    }

    fun remove(site: SiteType, query: String) {
        save(site, load(site).filterNot { it == query })
    }

    fun clear(site: SiteType) = save(site, emptyList())

    private fun save(site: SiteType, list: List<String>) {
        Preferences.preferenceSp.edit {
            putString(key(site), HJson.encodeToString(list))
        }
    }
}

@Composable
fun SiteSearchAppBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    hint: String,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    onOpenAdvanced: (() -> Unit)? = null,
    onFocusChanged: (Boolean) -> Unit = {},
    historySite: SiteType? = null,
) {
    Column(modifier) {
        SearchAppBar(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = {
                if (historySite != null) SiteSearchHistory.push(historySite, query)
                onSubmit()
            },
            onBack = onBack,
            onOpenAdvancedSearch = onOpenAdvanced,
            onFocusChanged = onFocusChanged,
            focusRequester = focusRequester,
            hint = hint,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * Empty state of a site's search page. With [site] and [onPick] it shows the site's recent
 * searches (filtered by what is being typed), like Hanime1's search page; with no history yet
 * it falls back to the plain [text] prompt.
 */
@Composable
fun SiteSearchPrompt(
    text: String,
    modifier: Modifier = Modifier,
    site: SiteType? = null,
    query: String = "",
    onPick: ((String) -> Unit)? = null,
) {
    if (site == null || onPick == null) {
        SiteSearchPromptContent(text, modifier)
        return
    }
    SiteRecentSearches(site, query, onPick, modifier) {
        SiteSearchPromptContent(text, modifier)
    }
}

/** True when [site] has recent searches that match what is being typed in [query]. */
fun siteHasRecentSearches(site: SiteType, query: String): Boolean {
    val typed = query.trim()
    val all = SiteSearchHistory.load(site)
    return if (typed.isEmpty()) all.isNotEmpty()
    else all.any { it.contains(typed, ignoreCase = true) }
}

/**
 * Hanime1-style "Recent searches" list for [site]. Shows [fallback] when there is nothing to
 * list (no history, or nothing matches the typed [query]).
 */
@Composable
fun SiteRecentSearches(
    site: SiteType,
    query: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {},
) {
    var version by remember { mutableStateOf(0) }
    val all = remember(site, version) { SiteSearchHistory.load(site) }
    val typed = query.trim()
    val shown = remember(all, typed) {
        if (typed.isEmpty()) all.take(10)
        else all.filter { it.contains(typed, ignoreCase = true) }
    }
    if (shown.isEmpty()) {
        fallback()
        return
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            text = stringResource(R.string.recent_searches),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        shown.forEach { entry ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        SiteSearchHistory.push(site, entry)
                        onPick(entry)
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(
                    Icons.Default.Search, null,
                    Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = entry,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = {
                        SiteSearchHistory.remove(site, entry)
                        version++
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.Default.Close,
                        stringResource(R.string.delete),
                        Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SiteSearchPromptContent(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(
            Icons.Default.Search, null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
