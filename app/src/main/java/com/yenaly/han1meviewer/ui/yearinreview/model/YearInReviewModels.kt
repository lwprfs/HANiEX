package com.yenaly.han1meviewer.ui.yearinreview.model

import androidx.annotation.StringRes
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.HanimeAdvancedSearchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.SideDishEntity
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import java.time.LocalDate
import java.time.ZoneId

data class YearInReviewInput(
    val year: Int,
    val zone: ZoneId,
    val today: LocalDate,
    val firstInstallTimeMillis: Long,
    val watchHistory: List<WatchHistoryEntity>,
    val checkInRecords: List<CheckInRecordEntity>,
    val sideDishes: Map<String, SideDishEntity>,
    val downloads: List<HanimeDownloadEntity>,
    val keyframes: List<HKeyframeEntity>,
    val advancedSearches: List<HanimeAdvancedSearchHistoryEntity>,
    val searches: List<SearchHistoryEntity>,
)

data class CoverRef(
    val videoCode: String,
    val title: String,
    val coverUrl: String,
)

data class TagCount(
    val name: String,
    val count: Int,
)

data class TopVideo(
    val videoCode: String,
    val title: String,
    val coverUrl: String,
    val count: Int,
)

data class WatchStats(
    val count: Int = 0,
    val watchedCount: Int = 0,
    val watchedRate: Int = 0,
    val monthly: IntArray = IntArray(12),
    val hourOfDay: IntArray = IntArray(24),
    val totalMinutes: Long = 0,
    val covers: List<CoverRef> = emptyList(),
    val newestRatio: Int = 0,
    val earliest: CoverRef? = null,
    val earliestDate: LocalDate? = null,
    val totalOpenCount: Int = 0,
    val topVideos: List<TopVideo> = emptyList(),
    val topTags: List<TagCount> = emptyList(),
    val topArtists: List<TagCount> = emptyList(),
    val topGenres: List<TagCount> = emptyList(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as WatchStats

        if (count != other.count) return false
        if (watchedCount != other.watchedCount) return false
        if (watchedRate != other.watchedRate) return false
        if (totalMinutes != other.totalMinutes) return false
        if (newestRatio != other.newestRatio) return false
        if (totalOpenCount != other.totalOpenCount) return false
        if (!monthly.contentEquals(other.monthly)) return false
        if (!hourOfDay.contentEquals(other.hourOfDay)) return false
        if (covers != other.covers) return false
        if (earliest != other.earliest) return false
        if (earliestDate != other.earliestDate) return false
        if (topVideos != other.topVideos) return false
        if (topTags != other.topTags) return false
        if (topArtists != other.topArtists) return false
        if (topGenres != other.topGenres) return false

        return true
    }

    override fun hashCode(): Int {
        var result = count
        result = 31 * result + watchedCount
        result = 31 * result + watchedRate
        result = 31 * result + totalMinutes.hashCode()
        result = 31 * result + newestRatio
        result = 31 * result + totalOpenCount
        result = 31 * result + monthly.contentHashCode()
        result = 31 * result + hourOfDay.contentHashCode()
        result = 31 * result + covers.hashCode()
        result = 31 * result + earliest.hashCode()
        result = 31 * result + earliestDate.hashCode()
        result = 31 * result + topVideos.hashCode()
        result = 31 * result + topTags.hashCode()
        result = 31 * result + topArtists.hashCode()
        result = 31 * result + topGenres.hashCode()
        return result
    }
}

data class CheckInStats(
    val total: Int = 0,
    val days: Int = 0,
    val bestStreak: Int = 0,
    val typeCounts: Map<String, Int> = emptyMap(),
    val heatmap: Map<LocalDate, Int> = emptyMap(),
    val hourOfDay: IntArray = IntArray(24),
    val totalFeelingChars: Int = 0,
    val longestFeeling: String = "",
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CheckInStats

        if (total != other.total) return false
        if (days != other.days) return false
        if (bestStreak != other.bestStreak) return false
        if (totalFeelingChars != other.totalFeelingChars) return false
        if (typeCounts != other.typeCounts) return false
        if (heatmap != other.heatmap) return false
        if (!hourOfDay.contentEquals(other.hourOfDay)) return false
        if (longestFeeling != other.longestFeeling) return false

        return true
    }

    override fun hashCode(): Int {
        var result = total
        result = 31 * result + days
        result = 31 * result + bestStreak
        result = 31 * result + totalFeelingChars
        result = 31 * result + typeCounts.hashCode()
        result = 31 * result + heatmap.hashCode()
        result = 31 * result + hourOfDay.contentHashCode()
        result = 31 * result + longestFeeling.hashCode()
        return result
    }
}

data class SideDishStats(
    val title: String,
    val videoCode: String,
    val coverUrl: String,
    val count: Int,
    val unique: Int,
)

data class SearchStats(
    val advancedCount: Int = 0,
    val topTags: List<TagCount> = emptyList(),
    val topBrands: List<TagCount> = emptyList(),
    val topGenres: List<TagCount> = emptyList(),
    val simpleCount: Int = 0,
    val topQueries: List<TagCount> = emptyList(),
)

data class DownloadStats(
    val count: Int = 0,
    val totalBytes: Long = 0,
    val topQuality: String? = null,
    val covers: List<CoverRef> = emptyList(),
)

data class KeyframeStats(
    val videos: Int = 0,
    val keyframes: Int = 0,
    val prompts: Int = 0,
    val imported: Int = 0,
)

enum class Chronotype(@param:StringRes val titleRes: Int) {
    DEEP_NIGHT(R.string.yr_chrono_deep_night),
    MIDNIGHT(R.string.yr_chrono_midnight),
    MORNING(R.string.yr_chrono_morning),
    AFTERNOON(R.string.yr_chrono_afternoon),
    EVENING(R.string.yr_chrono_evening),
    NONE(R.string.yr_chrono_none),
}

enum class WatchRateTier(@param:StringRes val quipRes: Int) {
    NONE(R.string.yr_watch_rate_none),
    PICKER(R.string.yr_watch_rate_picker),
    CURIOUS(R.string.yr_watch_rate_curious),
    MOSTLY(R.string.yr_watch_rate_mostly),
    PERFECTIONIST(R.string.yr_watch_rate_perfectionist),
}

enum class CheckInTier(@param:StringRes val titleRes: Int, @param:StringRes val descRes: Int) {
    SAGE(R.string.yr_checkin_tier_sage_title, R.string.yr_checkin_tier_sage_desc),
    HEALTHY(R.string.yr_checkin_tier_healthy_title, R.string.yr_checkin_tier_healthy_desc),
    MODERATE(R.string.yr_checkin_tier_moderate_title, R.string.yr_checkin_tier_moderate_desc),
    NICE(R.string.yr_checkin_tier_nice_title, R.string.yr_checkin_tier_nice_desc),
    STRONG(R.string.yr_checkin_tier_strong_title, R.string.yr_checkin_tier_strong_desc),
    LEGEND(R.string.yr_checkin_tier_legend_title, R.string.yr_checkin_tier_legend_desc),
}

enum class DishBreadth(@param:StringRes val quipRes: Int) {
    NONE(R.string.yr_dish_breadth_none),
    ONE(R.string.yr_dish_breadth_one),
    FEW(R.string.yr_dish_breadth_few),
    WIDE(R.string.yr_dish_breadth_wide),
}

enum class Personality(
    val emoji: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
) {
    LEGEND("👑", R.string.yr_persona_legend, R.string.yr_persona_legend_desc),
    CAPTAIN("✈️", R.string.yr_persona_captain, R.string.yr_persona_captain_desc),
    KEYFRAME_RADAR("📡", R.string.yr_persona_radar, R.string.yr_persona_radar_desc),
    HOARDER("🐹", R.string.yr_persona_hoarder, R.string.yr_persona_hoarder_desc),
    NIGHT_SAGE("🌙", R.string.yr_persona_night_sage, R.string.yr_persona_night_sage_desc),
    SCHOLAR("📜", R.string.yr_persona_scholar, R.string.yr_persona_scholar_desc),
    FIRST_LOVE("🌕", R.string.yr_persona_first_love, R.string.yr_persona_first_love_desc),
    NEW_CHASER("🆕", R.string.yr_persona_new_chaser, R.string.yr_persona_new_chaser_desc),
    ARCHAEOLOGIST("🏺", R.string.yr_persona_archaeologist, R.string.yr_persona_archaeologist_desc),
    COMPLETIONIST("📖", R.string.yr_persona_completionist, R.string.yr_persona_completionist_desc),
    SPEEDRUNNER("⚡", R.string.yr_persona_speedrunner, R.string.yr_persona_speedrunner_desc),
    CENTURY_CLUB("💯", R.string.yr_persona_century, R.string.yr_persona_century_desc),
    GOURMET("🍱", R.string.yr_persona_gourmet, R.string.yr_persona_gourmet_desc),
    FAITHFUL("❤️", R.string.yr_persona_faithful, R.string.yr_persona_faithful_desc),
    SEARCHER("🔍", R.string.yr_persona_searcher, R.string.yr_persona_searcher_desc),
    SPRINT_FINISHER("🏁", R.string.yr_persona_sprinter, R.string.yr_persona_sprinter_desc),
    WELLNESS("🧘", R.string.yr_persona_wellness, R.string.yr_persona_wellness_desc),
    NIGHT_OWL("✈️", R.string.yr_persona_night_owl, R.string.yr_persona_night_owl_desc),
    EARLY_BIRD("🌅", R.string.yr_persona_early_bird, R.string.yr_persona_early_bird_desc),
    LOW_KEY("🎭", R.string.yr_persona_low_key, R.string.yr_persona_low_key_desc),
}

sealed interface PersonalityReason {
    data class CheckInTotal(val total: Int) : PersonalityReason
    data class Keyframes(val count: Int) : PersonalityReason
    data class Downloads(val count: Int, val bytes: Long) : PersonalityReason
    data class NightPeak(val hour: Int) : PersonalityReason
    data class FeelingChars(val chars: Int) : PersonalityReason
    data class WatchedRate(val pct: Int) : PersonalityReason
    data class NewestRatio(val pct: Int) : PersonalityReason
    data class NoCheckIn(val watched: Int) : PersonalityReason
    data class OpenCount(val opens: Int, val videos: Int) : PersonalityReason
    data class CheckInDays(val days: Int) : PersonalityReason
    data class TopVideoOpens(val count: Int) : PersonalityReason
    data class VideosWatched(val count: Int) : PersonalityReason
    data class SideDishes(val unique: Int) : PersonalityReason
    data class TopSideDish(val count: Int) : PersonalityReason
    data class SearchCount(val total: Int) : PersonalityReason
    data class DecemberShare(val pct: Int) : PersonalityReason}

data class PersonalityVerdict(
    val personality: Personality,
    val reasons: List<PersonalityReason>,
    val tags: List<Personality> = emptyList(),
)

data class YearInReviewReport(
    val year: Int,
    val isOngoing: Boolean,
    val installDate: LocalDate?,
    val daysTogether: Long,
    val watch: WatchStats = WatchStats(),
    val checkIn: CheckInStats = CheckInStats(),
    val sideDish: SideDishStats? = null,
    val search: SearchStats = SearchStats(),
    val download: DownloadStats = DownloadStats(),
    val keyframe: KeyframeStats = KeyframeStats(),
    val chronotype: Chronotype = Chronotype.NONE,
    val watchRateTier: WatchRateTier = WatchRateTier.NONE,
    val checkInTier: CheckInTier = CheckInTier.SAGE,
    val dishBreadth: DishBreadth = DishBreadth.NONE,
    val personality: PersonalityVerdict,
) {
    val isEmpty: Boolean get() = watch.count == 0 && checkIn.total == 0
}

fun YearInReviewReport.withRefreshedCovers(refreshed: Map<String, String>): YearInReviewReport {
    if (refreshed.isEmpty()) return this
    fun CoverRef.withFresh(): CoverRef = refreshed[videoCode]?.let { copy(coverUrl = it) } ?: this
    return copy(
        watch = watch.copy(
            covers = watch.covers.map { it.withFresh() },
            topVideos = watch.topVideos.map { video ->
                refreshed[video.videoCode]?.let { video.copy(coverUrl = it) } ?: video
            },
            earliest = watch.earliest?.withFresh(),
        ),
        sideDish = sideDish?.let { dish ->
            refreshed[dish.videoCode]?.let { dish.copy(coverUrl = it) } ?: dish
        },
        download = download.copy(covers = download.covers.map { it.withFresh() }),
    )
}

fun YearInReviewReport.coverUrlOf(videoCode: String): String? {
    watch.covers.firstOrNull { it.videoCode == videoCode }?.let { return it.coverUrl }
    watch.topVideos.firstOrNull { it.videoCode == videoCode }?.let { return it.coverUrl }
    watch.earliest?.takeIf { it.videoCode == videoCode }?.let { return it.coverUrl }
    download.covers.firstOrNull { it.videoCode == videoCode }?.let { return it.coverUrl }
    sideDish?.takeIf { it.videoCode == videoCode }?.let { return it.coverUrl }
    return null
}
