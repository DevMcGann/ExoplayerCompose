package com.gsoft.exoplayercompose.di

import com.gsoft.exoplayercompose.data.api.VideoApiService
import com.gsoft.exoplayercompose.data.repository.VideoRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideVideoRepository(apiService: VideoApiService): VideoRepository {
        return VideoRepository(apiService)
    }
}

