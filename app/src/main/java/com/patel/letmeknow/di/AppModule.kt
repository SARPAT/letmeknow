package com.patel.letmeknow.di

import com.patel.letmeknow.data.local.ReminderDao
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.data.repository.ReminderRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideReminderRepository(reminderDao: ReminderDao): ReminderRepository =
        ReminderRepositoryImpl(reminderDao)
}
