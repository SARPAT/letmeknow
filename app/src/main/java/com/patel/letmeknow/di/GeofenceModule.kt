package com.patel.letmeknow.di

import com.patel.letmeknow.data.remote.SarvamApiService
import com.patel.letmeknow.data.repository.TtsRepository
import com.patel.letmeknow.data.repository.TtsRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object GeofenceModule {

    @Provides
    @Singleton
    fun provideTtsRepository(sarvamApiService: SarvamApiService): TtsRepository =
        TtsRepositoryImpl(sarvamApiService)
}
