package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.video

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.EpisodeInfo
import com.yenaly.han1meviewer.ui.component.ExpandableRichText
import com.yenaly.han1meviewer.ui.component.SiteInfoRow
import com.yenaly.han1meviewer.ui.component.SiteInfoValue
import com.yenaly.han1meviewer.ui.component.SiteVideoInfoBox
import com.yenaly.han1meviewer.ui.component.SiteVideoTags

/** Synopsis in an expandable box. Hidden when the episode has no synopsis. */
@Composable
fun HentaiMamaEpisodeDescription(
    info: EpisodeInfo,
    modifier: Modifier = Modifier,
) {
    val fullSynopsis: String = buildString {
        val short: String? = info.synopsisShort
        if (!short.isNullOrBlank()) append(short)
        val long: String? = info.synopsisLong
        if (!long.isNullOrBlank()) {
            if (isNotEmpty()) append(" ")
            append(long)
        }
    }.trim()
    if (fullSynopsis.isNotEmpty()) {
        ExpandableRichText(text = fullSynopsis, modifier = modifier)
    }
}

/** Studio / series box. Hidden when there is neither a studio nor a series link. */
@Composable
fun HentaiMamaEpisodeInfoBox(
    info: EpisodeInfo,
    onSeriesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val studioName: String? = info.studio?.takeIf { it.isNotBlank() }
    val seriesLabel = stringResource(R.string.hm_series)
    SiteVideoInfoBox(
        modifier = modifier,
        rows = listOf(
            SiteInfoRow(
                label = stringResource(R.string.site_info_studio),
                values = listOfNotNull(
                    studioName?.let { SiteInfoValue(text = it, onClick = onSeriesClick.takeIf { info.seriesUrl != null }) },
                ),
            ),
            SiteInfoRow(
                label = seriesLabel,
                values = listOfNotNull(
                    info.seriesUrl?.let {
                        SiteInfoValue(text = info.title, onClick = onSeriesClick)
                    },
                ),
            ),
        ),
    )
}

/** Expandable genre chips (no box). */
@Composable
fun HentaiMamaEpisodeGenres(
    info: EpisodeInfo,
    onGenreClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (info.genres.isEmpty()) return
    val genreNames = remember(info.genres) { info.genres.map { it.name } }
    SiteVideoTags(
        tags = genreNames,
        modifier = modifier,
        onTagClick = onGenreClick,
    )
}
