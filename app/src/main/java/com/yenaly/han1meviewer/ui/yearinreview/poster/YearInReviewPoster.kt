package com.yenaly.han1meviewer.ui.yearinreview.poster

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.yearinreview.model.YearInReviewReport
import com.yenaly.han1meviewer.ui.yearinreview.screen.personaDescription
import com.yenaly.han1meviewer.ui.yearinreview.screen.reasonText
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

object YearInReviewPosterSpec {
    const val WIDTH_DP = 360
    const val HEIGHT_DP = 640
    const val EXPORT_DENSITY = 3f
}

private val PosterBgTop = Color(0xFF17153A)
private val PosterBgMid = Color(0xFF3B1F55)
private val PosterBgBottom = Color(0xFF6B2147)
private val PosterText = Color(0xFFF8FAFC)
private val PosterTextDim = Color(0xFFC4B5FD)
private val PosterAccent = Color(0xFFF472B6)
private val PosterGold = Color(0xFFFBBF24)

data class PosterStat(
    val label: String,
    val value: String,
    val unit: String,
)

@Composable
fun posterStats(report: YearInReviewReport): List<PosterStat> {
    val mandatory = listOf(
        PosterStat(
            label = stringResource(R.string.yr_poster_label_watch),
            value = report.watch.count.toString(),
            unit = stringResource(R.string.yr_poster_unit_videos),
        ),
        PosterStat(
            label = stringResource(R.string.yr_poster_label_checkin),
            value = report.checkIn.total.toString(),
            unit = stringResource(R.string.yr_poster_unit_times),
        ),
    )
    val optional = listOfNotNull(
        if (report.watch.count > 0) {
            PosterStat(
                label = stringResource(R.string.yr_poster_label_watched),
                value = "${report.watch.watchedRate}%",
                unit = "",
            )
        } else {
            null
        },
        report.sideDish?.takeIf { it.unique > 0 }?.let {
            PosterStat(stringResource(R.string.yr_poster_label_dish), it.unique.toString(), stringResource(R.string.yr_poster_unit_dish))
        },
        report.peakHourOrNull()?.let {
            PosterStat(stringResource(R.string.yr_poster_label_peak), it.toString(), stringResource(R.string.yr_poster_unit_hour))
        },
        report.keyframe.takeIf { it.keyframes > 0 }?.let {
            PosterStat(stringResource(R.string.yr_poster_label_keyframe), it.keyframes.toString(), stringResource(R.string.yr_poster_unit_keyframe))
        },
        report.download.takeIf { it.count > 0 }?.let {
            PosterStat(stringResource(R.string.yr_poster_label_download), it.count.toString(), stringResource(R.string.yr_poster_unit_videos))
        },
        PosterStat(stringResource(R.string.yr_poster_label_days), report.daysTogether.toString(), stringResource(R.string.yr_poster_unit_days)),
    )
    return (mandatory + optional).take(POSTER_STAT_CELLS)
}

private const val POSTER_STAT_CELLS = 6
private const val POSTER_TAG_LIMIT = 3

private fun YearInReviewReport.peakHourOrNull(): Int? {
    var peak = -1
    var best = 0
    for (hour in 0..23) {
        val value = watch.hourOfDay[hour] + checkIn.hourOfDay[hour]
        if (value > best) {
            best = value
            peak = hour
        }
    }
    return peak.takeIf { it >= 0 }
}

@Composable
fun YearInReviewPosterContent(
    report: YearInReviewReport,
    covers: List<ImageBitmap>,
    modifier: Modifier = Modifier,
    userName: String? = null,
) {
    val verdict = report.personality
    val persona = verdict.personality
    val stats = posterStats(report)
    val appName = stringResource(R.string.app_launcher_name)
    val title = if (userName.isNullOrBlank()) {
        stringResource(R.string.yr_poster_title, report.year)
    } else {
        stringResource(R.string.yr_poster_title_named, userName, report.year)
    }
    val tags = verdict.tags.take(POSTER_TAG_LIMIT)
        .map { "#${stringResource(it.titleRes)}" }
        .joinToString("  ")
    val because = verdict.reasons.firstOrNull()?.let { reasonText(it) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to PosterBgTop,
                    0.55f to PosterBgMid,
                    1f to PosterBgBottom,
                )
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 1.05f, size.height * 0.10f),
            )
            drawCircle(
                color = PosterAccent.copy(alpha = 0.16f),
                radius = size.width * 0.30f,
                center = Offset(size.width * 0.08f, size.height * 0.60f),
            )
            drawCircle(
                color = PosterGold.copy(alpha = 0.12f),
                radius = size.width * 0.17f,
                center = Offset(size.width * 0.92f, size.height * 0.78f),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
        ) {
            Text(
                text = appName,
                style = TextStyle(
                    fontSize = 12.sp,
                    letterSpacing = 3.sp,
                    color = PosterTextDim,
                ),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Black,
                color = PosterText,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = persona.emoji, fontSize = 40.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(persona.titleRes).removeTrailingEmoji(persona.emoji),
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = PosterText,
                    )
                    Text(
                        text = personaDescription(report, persona),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = PosterTextDim,
                        maxLines = 2,
                    )
                }
            }
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = tags,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PosterAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            stats.chunked(3).forEach { rowStats ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowStats.forEach { stat ->
                        PosterStatCell(stat = stat, modifier = Modifier.weight(1f))
                    }
                    repeat(3 - rowStats.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            if (because != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${stringResource(R.string.yr_persona_because)} · $because",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PosterGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            val tiles = covers.take(6)
            val shown = tiles.ifEmpty { List(3) { null } }
            shown.chunked(3).forEach { rowCovers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowCovers.forEach { cover ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                        ) {
                            if (cover != null) {
                                Image(
                                    bitmap = cover,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                        }
                    }
                    repeat(3 - rowCovers.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            Spacer(modifier = Modifier.weight(1f))
            HorizontalDivider(color = Color.White.copy(alpha = 0.18f), thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.yr_avatar),
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.yr_cover_bubble),
                        fontSize = 12.sp,
                        color = PosterText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.yr_poster_footer, appName),
                        fontSize = 11.sp,
                        color = PosterTextDim,
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterStatCell(stat: PosterStat, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = stat.label, fontSize = 11.sp, color = PosterTextDim, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stat.value,
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Black,
                color = PosterText,
                maxLines = 1,
            )
            if (stat.unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(text = stat.unit, fontSize = 11.sp, color = PosterTextDim, modifier = Modifier.padding(bottom = 3.dp), maxLines = 1)
            }
        }
    }
}

@Stable
class PosterExportState {
    internal var layer: GraphicsLayer? = null
    var isAttached by mutableStateOf(false)
        internal set

    suspend fun capture(): Bitmap? {
        val graphicsLayer = layer ?: return null
        val ready = withTimeoutOrNull(2_000L.milliseconds) {
            while (graphicsLayer.size.width <= 0 || graphicsLayer.size.height <= 0) {
                withFrameNanos { }
            }
            true
        } ?: return null
        if (!ready) return null
        return runCatching {
            graphicsLayer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        }.getOrNull()
    }
}

@Composable
fun PosterExportLayer(
    state: PosterExportState,
    report: YearInReviewReport,
    covers: List<ImageBitmap>,
    modifier: Modifier = Modifier,
    userName: String? = null,
) {
    val layer = rememberGraphicsLayer()
    DisposableEffect(layer) {
        state.layer = layer
        state.isAttached = true
        onDispose {
            state.isAttached = false
            state.layer = null
        }
    }
    val [widthDp, heightDp] = posterSizeDp(YearInReviewPosterSpec.EXPORT_DENSITY)
    Box(
        modifier = modifier
            .requiredSize(widthDp, heightDp)
            .clearAndSetSemantics { }
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
    ) {
        CompositionLocalProvider(
            LocalDensity provides Density(YearInReviewPosterSpec.EXPORT_DENSITY, fontScale = 1f),
        ) {
            YearInReviewPosterContent(report = report, covers = covers, userName = userName)
        }
    }
}

@Composable
fun YearInReviewPosterPreview(
    report: YearInReviewReport,
    covers: List<ImageBitmap>,
    modifier: Modifier = Modifier,
    userName: String? = null,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val widthPx = constraints.maxWidth.toFloat()
        if (widthPx > 0f && constraints.hasBoundedWidth) {
            val density = widthPx / YearInReviewPosterSpec.WIDTH_DP
            val heightPx = YearInReviewPosterSpec.HEIGHT_DP * density
            val outer = LocalDensity.current
            Box(
                modifier = Modifier
                    .width(with(outer) { widthPx.toDp() })
                    .height(with(outer) { heightPx.toDp() }),
            ) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density, fontScale = 1f),
                ) {
                    YearInReviewPosterContent(report = report, covers = covers, userName = userName)
                }
            }
        }
    }
}

@Composable
private fun posterSizeDp(targetDensity: Float): Pair<Dp, Dp> {
    val outer = LocalDensity.current
    return with(outer) {
        (YearInReviewPosterSpec.WIDTH_DP * targetDensity).toDp() to
            (YearInReviewPosterSpec.HEIGHT_DP * targetDensity).toDp()
    }
}

private fun String.removeTrailingEmoji(emoji: String): String =
    if (endsWith(emoji)) removeSuffix(emoji).trimEnd() else this
