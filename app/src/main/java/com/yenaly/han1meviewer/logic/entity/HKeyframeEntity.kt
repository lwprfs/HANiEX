@file:Suppress("PLUGIN_IS_NOT_ENABLED")

package com.yenaly.han1meviewer.logic.entity

import android.util.Log
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.MultiItemEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

interface HKeyframeType : MultiItemEntity {
    companion object {
        const val H_KEYFRAME = 0
        const val HEADER = 1
    }
}

@Serializable
@Entity
@TypeConverters(HKeyframeEntity.KeyframeTypeConverter::class)
data class HKeyframeEntity(
    @PrimaryKey val videoCode: String,
    val title: String,

    val keyframes: MutableList<Keyframe>,

    val lastModifiedTime: Long = -1,

    val createdTime: Long = -1,

    val author: String? = null,
) : HKeyframeType {

    @Ignore
    val group: String? = null

    @Ignore
    val episode: Int = -1

    @Ignore
    override val itemType: Int = HKeyframeType.H_KEYFRAME

    @Serializable
    data class Keyframe(

        val position: Long = 0,

        val prompt: String? = null,
    )

    class KeyframeTypeConverter {
        @TypeConverter
        fun fromKeyframeList(keyframes: MutableList<Keyframe>): String =
            HKeyframeJson.encodeToString(keyframes)

        @TypeConverter
        fun toKeyframeList(keyframes: String): MutableList<Keyframe> = runCatching {
            HKeyframeJson.decodeFromString<MutableList<Keyframe>>(keyframes)
        }.getOrElse {
            Log.e(TAG, "关键帧解析失败（${keyframes.length} 字符），按空列表处理", it)
            mutableListOf()
        }
    }
}

data class HKeyframeHeader(
    val title: String,

    val attached: List<HKeyframeEntity>,
    override val itemType: Int = HKeyframeType.HEADER,
) : HKeyframeType

private const val TAG = "HKeyframeEntity"

internal val HKeyframeJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}
