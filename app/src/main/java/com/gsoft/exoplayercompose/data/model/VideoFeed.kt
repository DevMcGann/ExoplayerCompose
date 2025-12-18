package com.gsoft.exoplayercompose.data.model

import com.google.gson.annotations.SerializedName

data class VideoFeed(
    @SerializedName("hits") val hits: List<VideoItem>?,
    @SerializedName("total") val total: Int?
)

data class VideoItem(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("media") val media: Media,
    @SerializedName("files") val files: List<FileItem>?
) {
    fun getThumbnailUrl(): String? {
        return files?.firstOrNull { it.isDefault }?.url
    }
}

data class Media(
    @SerializedName("url") val url: String
)

data class FileItem(
    @SerializedName("url") val url: String,
    @SerializedName("isDefault") val isDefault: Boolean
)

