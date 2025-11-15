package com.fizzd.ysplayer.model

import android.os.Parcelable
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.parcelize.Parcelize

@JsonClass(generateAdapter = true)
data class ConfigFile(
    @Json(name = "manifest_version") val manifestVersion: Double = 0.38,
    @Json(name = "videos") val videos: MutableList<VideoItem> = mutableListOf()
)

@Parcelize
@JsonClass(generateAdapter = true)
data class VideoItem(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "name") var name: String = "",
    @Json(name = "comments") var comments: String = "",
    @Json(name = "videoPath") var videoPath: String = "",
    @Json(name = "subtitlePath") var subtitlePath: String = "",
    @Json(name = "tags") var tags: List<String> = emptyList(),
    @Json(name = "lastPosition") var lastPosition: Long = 0
) : Parcelable

