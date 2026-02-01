package com.scamdetector.di

import com.scamdetector.data.repository.PreferencesRepositoryImpl
import com.scamdetector.data.repository.TriggerRepositoryImpl
import com.scamdetector.domain.repository.PreferencesRepository
import com.scamdetector.domain.repository.TriggerRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindTriggerRepository(
        impl: TriggerRepositoryImpl
    ): TriggerRepository
    
    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(
        impl: PreferencesRepositoryImpl
    ): PreferencesRepository
}
