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
    val tags: String? = null,
    val genre: String? = null,
    val artist: String? = null,
    val durationMs: Long? = null,
    val watchCount: Int = 1,
    val firstWatchDate: Long? = null,
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
) {

    val releaseDateDays: Int
        get() = (releaseDate / (24 * 60 * 60 * 1000)).toInt()

    companion object {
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
