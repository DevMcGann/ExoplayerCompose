package com.gsoft.exoplayercompose.data.repository

import com.gsoft.exoplayercompose.data.api.VideoApiService
import com.gsoft.exoplayercompose.data.model.VideoItem

class VideoRepository(
    private val apiService: VideoApiService
) {
    suspend fun getVideos(feedUrl: String): List<VideoItem> {
        val feed = apiService.getVideoFeed(feedUrl)
        android.util.Log.d("VideoRepository", "Feed recibido, hits: ${feed.hits?.size ?: "null"}, total: ${feed.total}")
        return feed.hits ?: emptyList()
    }
}

