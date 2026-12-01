package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "blinkgirl_watch_history")
data class BlinkgirlHistoryEntity(
    @PrimaryKey
    val videoCode: String,
    val title: String,
    val coverUrl: String,
    val watchDate: Long,
    val lastPage: Int = 1,
    val watchCount: Int = 1,
)
