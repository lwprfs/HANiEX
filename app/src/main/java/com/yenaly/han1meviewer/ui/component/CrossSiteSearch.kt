package com.yenaly.han1meviewer.ui.component

import com.yenaly.han1meviewer.R
import androidx.compose.ui.res.stringResource
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.yenaly.han1meviewer.SitesHub.MissAV.cloudflare.CloudflareChallengeException
import com.yenaly.han1meviewer.SitesHub.MissAV.cloudflare.MissAvCloudflareSolver
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostImageLoader
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostRepo
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockImageLoader
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockRepo
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruImageLoader
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavImageLoader
import com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavRepo
import com.yenaly.han1meviewer.logic.exception.CloudFlareBlockedException
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.ui.navigation.PendingVideoOpen
import com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jsoup.Jsoup
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

data class CrossSiteHit(
    val site: SiteType,
    val title: String,
    val coverUrl: String,
    val videoCode: String,
    val path: String? = null,
) {
    fun toOpenRequest() = PendingVideoOpen(site = site, videoCode = videoCode, path = path, title = title)
}

sealed interface CrossSiteState {
    data object Idle : CrossSiteState
    data object Loading : CrossSiteState
    data class Done(val hits: List<CrossSiteHit>) : CrossSiteState
    data class Error(val message: String) : CrossSiteState
}

object CrossSiteSearch {

    private val CODE_REGEX = Regex("""^\s*(\d{0,3}[A-Za-z]{2,7})[-_ ]?(\d{2,5})\s*$""")

    fun looksLikeJavCode(query: String): Boolean = CODE_REGEX.matches(query)

    fun normalize(query: String): String? {
        val m = CODE_REGEX.find(query) ?: return null
        return "${m.groupValues[1].uppercase()}-${m.groupValues[2]}"
    }

    private val SEARCHABLE = listOf(SiteType.MISSAV, SiteType.SUPJAV, SiteType.JAVMOST, SiteType.JAVDOCK, SiteType.JAVGURU)

    /** All sites that can be searched alongside [site]. Empty if [site] is not a multisite host. */
    fun otherSites(site: SiteType): List<SiteType> =
        if (site in SEARCHABLE) SEARCHABLE.filter { it != site } else emptyList()

    /** Every searchable site, [site] included, so the person can pick any subset. */
    fun searchableWith(site: SiteType): List<SiteType> =
        if (site in SEARCHABLE) SEARCHABLE else emptyList()

    /**
     * Searches every site in [targets] in parallel and reports each result as soon as it is ready.
     */
    suspend fun searchAll(
        context: Context,
        targets: List<SiteType>,
        rawQuery: String,
        onUpdate: (SiteType, CrossSiteState) -> Unit,
    ) = coroutineScope {
        targets.forEach { onUpdate(it, CrossSiteState.Loading) }
        targets.forEach { site ->
            launch { onUpdate(site, search(context, site, rawQuery)) }
        }
    }

    private fun key(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun matches(code: String, vararg texts: String) =
        texts.any { key(it).contains(key(code)) }

    private fun isCloudflare(t: Throwable?): Boolean {
        var cur = t
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur is CloudFlareBlockedException || cur is CloudflareChallengeException) return true
            if (cur.message?.contains("cloudflare", ignoreCase = true) == true) return true
            cur = cur.cause
            depth++
        }
        return false
    }

    private const val SUPJAV_TIMEOUT_MS = 150_000L
    private const val JAVMOST_TIMEOUT_MS = 60_000L
    private const val JAVGURU_TIMEOUT_MS = 60_000L
    private const val JAVDOCK_TIMEOUT_MS = 60_000L
    private const val MISSAV_PROBE_TIMEOUT_MS = 15_000L

    suspend fun search(context: Context, target: SiteType, rawQuery: String): CrossSiteState {
        val code = normalize(rawQuery) ?: return CrossSiteState.Done(emptyList())
        return try {
            when (target) {
                SiteType.SUPJAV -> withTimeoutOrNull(SUPJAV_TIMEOUT_MS) { searchSupJav(code) }
                    ?: CrossSiteState.Error(context.getString(R.string.cross_supjav_timeout))

                SiteType.MISSAV -> searchMissAv(context, code)
                SiteType.JAVMOST -> withTimeoutOrNull(JAVMOST_TIMEOUT_MS) { searchJavMost(code) }
                    ?: CrossSiteState.Error("JavMost took too long to answer")
                SiteType.JAVGURU -> withTimeoutOrNull(JAVGURU_TIMEOUT_MS) { searchJavGuru(code) }
                    ?: CrossSiteState.Error("JavGuru took too long to answer")

                SiteType.JAVDOCK -> withTimeoutOrNull(JAVDOCK_TIMEOUT_MS) { searchJavDock(code) }
                    ?: CrossSiteState.Error("JavDock took too long to answer")

                else -> CrossSiteState.Done(emptyList())
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            CrossSiteState.Error(e.message ?: context.getString(R.string.cross_search_failed))
        }
    }

    private suspend fun searchSupJav(code: String): CrossSiteState =
        SupJavRepo.search(code, 1).fold(
            onSuccess = { page ->
                CrossSiteState.Done(
                    page.items
                        .filter { matches(code, it.title) }
                        .map {
                            CrossSiteHit(SiteType.SUPJAV, it.title, it.coverUrl, it.videoCode)
                        }
                )
            },
            onFailure = { CrossSiteState.Error(it.message ?: "SupJav is not reachable") },
        )

    private suspend fun searchJavMost(code: String): CrossSiteState =
        JavMostRepo.search(code, 1).fold(
            onSuccess = { page ->
                CrossSiteState.Done(
                    page.items
                        .filter { matches(code, it.title, it.videoCode) }
                        .map { CrossSiteHit(SiteType.JAVMOST, it.title, it.coverUrl, it.videoCode) }
                )
            },
            onFailure = { CrossSiteState.Error(it.message ?: "JavMost is not reachable") },
        )

    private suspend fun searchJavGuru(code: String): CrossSiteState =
        JavGuruRepo.search(code, 1).fold(
            onSuccess = { page ->
                CrossSiteState.Done(
                    page.items
                        .filter { matches(code, it.title, it.videoCode) }
                        .map { CrossSiteHit(SiteType.JAVGURU, it.title, it.coverUrl, it.videoCode) }
                )
            },
            onFailure = { CrossSiteState.Error(it.message ?: "JavGuru is not reachable") },
        )

    private suspend fun searchJavDock(code: String): CrossSiteState =
        JavDockRepo.videos(JavDockConstants.searchUrl(code)).fold(
            onSuccess = { page ->
                CrossSiteState.Done(
                    page.items
                        .filter { matches(code, it.title, it.videoCode) }
                        .map { CrossSiteHit(SiteType.JAVDOCK, it.title, it.coverUrl, it.videoCode) }
                )
            },
            onFailure = { CrossSiteState.Error(it.message ?: "JavDock is not reachable") },
        )

    private sealed interface Probe {
        data class Found(val hit: CrossSiteHit) : Probe
        data object NotFound : Probe
        data object Cloudflare : Probe
        data class Failed(val message: String) : Probe
    }

    private suspend fun searchMissAv(context: Context, code: String): CrossSiteState {
        MissAvNetwork.init(context)
        val slug = code.lowercase()
        val variants = listOf("", "-uncensored-leak", "-chinese-subtitle", "-english-subtitle")

        suspend fun probeAll(): List<Probe> = coroutineScope {
            variants.map { suffix -> async(Dispatchers.IO) { probeMissAv(code, slug + suffix) } }
                .awaitAll()
        }

        var probes = probeAll()
        if (probes.any { it is Probe.Cloudflare } && probes.none { it is Probe.Found }) {
            if (MissAvCloudflareSolver.solve(context)) probes = probeAll()
        }
        val hits = probes.filterIsInstance<Probe.Found>().map { it.hit }
        return when {
            hits.isNotEmpty() -> CrossSiteState.Done(hits)
            probes.any { it is Probe.Cloudflare } ->
                CrossSiteState.Error("MissAV needs Cloudflare verification")

            probes.all { it is Probe.Failed } ->
                CrossSiteState.Error((probes.first() as Probe.Failed).message)

            else -> CrossSiteState.Done(emptyList())
        }
    }

    private suspend fun probeMissAv(code: String, slug: String): Probe {
        return try {
            withTimeoutOrNull(MISSAV_PROBE_TIMEOUT_MS) {
                val response = MissAvNetwork.missAvService.getVideoDetail("/en/$slug")
                when {
                    response.isSuccessful -> {
                        val doc = Jsoup.parse(response.body()?.string().orEmpty())
                        val title = doc.selectFirst("meta[property=og:title]")?.attr("content")
                            ?.takeIf { it.isNotBlank() }
                            ?: doc.title()
                        if (!matches(code, title)) return@withTimeoutOrNull Probe.NotFound
                        val cover = doc.selectFirst("meta[property=og:image]")?.attr("content")
                            ?.takeIf { it.isNotBlank() }
                            ?: "https://fourhoi.com/$slug/cover-t.jpg"
                        Probe.Found(
                            CrossSiteHit(
                                SiteType.MISSAV,
                                title.substringBefore(" - ").ifBlank { code },
                                cover,
                                slug,
                                "/en/$slug",
                            )
                        )
                    }

                    response.code() == 404 -> Probe.NotFound
                    response.code() == 403 || response.code() == 503 -> {
                        val body = response.errorBody()?.string().orEmpty()
                        if (body.contains("Just a moment") || body.contains("Cloudflare") ||
                            body.contains("cf_")
                        ) Probe.Cloudflare else Probe.Failed("HTTP ${response.code()}")
                    }

                    else -> Probe.Failed("HTTP ${response.code()}")
                }
            } ?: Probe.Failed("MissAV took too long to answer")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isCloudflare(e)) Probe.Cloudflare else Probe.Failed(e.message ?: "MissAV is not reachable")
        }
    }
}

@Composable
fun CrossSiteToggle(
    otherSites: List<SiteType>,
    enabled: Boolean,
    states: Map<SiteType, CrossSiteState>,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = otherSites.joinToString(", ") { CrossSiteNavigator.siteLabel(it) }
    val loading = states.values.any { it is CrossSiteState.Loading }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = enabled,
            onClick = { onToggle(!enabled) },
            label = { Text(stringResource(R.string.ui_cross_search_also, label)) },
            leadingIcon = {
                when {
                    enabled && loading -> CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )

                    enabled -> Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    else -> Unit
                }
            },
        )
        Text(
            text = if (enabled) stringResource(R.string.cross_tap_result, label)
            else stringResource(R.string.cross_off_hint, label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Site picker for multisite search: an "All" chip plus one chip per site. Any subset can be
 * chosen (one site, several, or all at once); at least one site always stays selected.
 */
@Composable
fun CrossSiteSelector(
    own: SiteType,
    sites: List<SiteType>,
    selected: Set<SiteType>,
    states: Map<SiteType, CrossSiteState>,
    onChange: (Set<SiteType>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allSelected = selected.containsAll(sites)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.cross_search_on),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, top = 6.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "all") {
                FilterChip(
                    selected = allSelected,
                    onClick = { onChange(if (allSelected) setOf(own) else sites.toSet()) },
                    label = { Text(stringResource(R.string.cross_all_sites)) },
                    leadingIcon = if (allSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                )
            }
            items(sites, key = { "site_$it" }) { site ->
                val isOn = site in selected
                val state = states[site]
                val loading = isOn && site != own && state is CrossSiteState.Loading
                val count = (state as? CrossSiteState.Done)?.hits?.size
                FilterChip(
                    selected = isOn,
                    onClick = {
                        val next = if (isOn) selected - site else selected + site
                        if (next.isNotEmpty()) onChange(next)
                    },
                    label = {
                        Text(
                            CrossSiteNavigator.siteLabel(site) +
                                if (isOn && site != own && count != null) " ($count)" else ""
                        )
                    },
                    leadingIcon = when {
                        loading -> {
                            { CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp) }
                        }

                        isOn -> {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        }

                        else -> null
                    },
                )
            }
        }
    }
}

private fun imageLoaderFor(context: Context, site: SiteType): ImageLoader? = when (site) {
    SiteType.SUPJAV -> SupJavImageLoader.get(context)
    SiteType.JAVMOST -> JavMostImageLoader.get(context)
    SiteType.JAVDOCK -> JavDockImageLoader.get(context)
    SiteType.JAVGURU -> JavGuruImageLoader.get(context)
    else -> null
}

private fun aspectFor(site: SiteType): Float =
    if (site == SiteType.SUPJAV || site == SiteType.JAVMOST || site == SiteType.JAVGURU) 320f / 216f else 16f / 9f

private val CARD_WIDTH = 170.dp

/**
 * Multisite results: one titled section per site, each a left-to-right scrollable row of cards.
 */
@Composable
fun CrossSiteResultsGrid(
    ownSite: SiteType,
    ownHits: List<CrossSiteHit>,
    otherSites: List<SiteType>,
    otherStates: Map<SiteType, CrossSiteState>,
    isLoadingMore: Boolean,
    onReachEnd: () -> Unit,
    onOpen: (CrossSiteHit) -> Unit,
    onRetryOther: () -> Unit,
    modifier: Modifier = Modifier,
    ownSelected: Boolean = true,
) {
    val context = LocalContext.current

    @Composable
    fun HitRow(hits: List<CrossSiteHit>, rowState: LazyListState, showSpinner: Boolean = false) {
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(hits.distinctBy { "${it.site}_${it.videoCode}_${it.path.orEmpty()}" }, key = { "${it.site}_${it.videoCode}_${it.path.orEmpty()}" }) { hit ->
                SiteVideoCard(
                    modifier = Modifier.width(CARD_WIDTH),
                    title = hit.title,
                    coverUrl = hit.coverUrl,
                    onClick = { onOpen(hit) },
                    aspectRatio = aspectFor(hit.site),
                    imageLoader = imageLoaderFor(context, hit.site),
                    playlistCode = hit.videoCode,
                    playlistSite = hit.site,
                )
            }
            if (showSpinner) {
                item(key = "trailing") { CenteredSpinner() }
            }
        }
    }

    val ownRowState = rememberLazyListState()
    val nearEnd by remember(ownRowState) {
        derivedStateOf {
            val info = ownRowState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(ownRowState, ownHits.size) {
        snapshotFlow { nearEnd }.distinctUntilChanged().filter { it && ownSelected }.collect { onReachEnd() }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ownSelected) {
            item(key = "own") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteHeader("${CrossSiteNavigator.siteLabel(ownSite)} (${ownHits.size})")
                    HitRow(
                        hits = ownHits,
                        rowState = ownRowState,
                        showSpinner = isLoadingMore,
                    )
                }
            }
        }

        items(otherSites, key = { "other_$it" }) { site ->
            val state = otherStates[site] ?: CrossSiteState.Idle
            val label = CrossSiteNavigator.siteLabel(site)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val count = (state as? CrossSiteState.Done)?.hits?.size
                SiteHeader(label + if (count != null) " ($count)" else "")
                when (state) {
                    is CrossSiteState.Loading, CrossSiteState.Idle -> Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.ui_cross_search_searching, label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is CrossSiteState.Error -> Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRetryOther) { Text(stringResource(R.string.retry)) }
                    }

                    is CrossSiteState.Done ->
                        if (state.hits.isEmpty()) {
                            Text(
                                text = stringResource(R.string.ui_cross_search_no_match, label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        } else {
                            HitRow(state.hits, rememberLazyListState())
                        }
                }
            }
        }
    }
}

@Composable
private fun SiteHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun CenteredSpinner() {
    Box(
        modifier = Modifier
            .width(48.dp)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) }
}
