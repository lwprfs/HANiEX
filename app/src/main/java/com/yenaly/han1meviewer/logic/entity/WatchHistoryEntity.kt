package com.yenaly.han1meviewer.logic.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity
data class WatchHistoryEntity(
    val coverUrl: String,
    val title: String,
    val releaseDate: Long,
    val watchDate: Long,
    val videoCode: String,
    val progress: Long = 0L,
    val watched: Boolean = false,
    /**
     * 影片标签（站点原文，逗号分隔）。history.db v6 起写入，更早的行为 null。
     * 供年度总结统计「年度标签」；写入时始终带上最新值。
     */
    val tags: String? = null,
    /** 影片类型（如 里番 / 泡面番），来自影片页的作者信息。 */
    val genre: String? = null,
    /** 作者 / 社团名。 */
    val artist: String? = null,
    /** 影片时长（毫秒）；站点未提供时长文字时为 null。 */
    val durationMs: Long? = null,
    /**
     * 本机打开过该影片的次数。同一次观看期间（见 [WatchHistoryDao] 的会话间隔）
     * 回到前台不重复计数。
     */
    val watchCount: Int = 1,
    /** 本机首次打开该影片的时刻；v6 之前的行迁移时取 watchDate。 */
    val firstWatchDate: Long? = null,
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
) {

    val releaseDateDays: Int
        get() = (releaseDate / (24 * 60 * 60 * 1000)).toInt()

    companion object {
        /**
         * 把站点的时长文字（`06:15` / `1:02:03`）解析成毫秒；无法识别时返回 null。
         */
        fun durationTextToMillis(text: String?): Long? {
            if (text.isNullOrBlank()) return null
            val parts = text.trim().split(":").map { it.trim().toIntOrNull() ?: return null }
            if (parts.isEmpty() || parts.size > 3) return null
            val h = if (parts.size == 3) parts[0] else 0
            val m = if (parts.size >= 2) parts[parts.size - 2] else 0
            val s = parts.last()
            if (m > 59 || s > 59) return null
            return ((h * 60L + m) * 60L + s) * 1000L
        }
    }
}
