package com.gsoft.exoplayercompose.data.api

import com.gsoft.exoplayercompose.data.model.VideoFeed
import retrofit2.http.GET
import retrofit2.http.Url

interface VideoApiService {
    @GET
    suspend fun getVideoFeed(@Url url: String): VideoFeed
}

