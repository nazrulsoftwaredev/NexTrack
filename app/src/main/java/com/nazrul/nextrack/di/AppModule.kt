package com.nazrul.nextrack.di

import com.nazrul.nextrack.core.domain.repository.LocalDataCleaner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun bindLocalDataCleaner(impl: LocalDataCleanerImpl): LocalDataCleaner
}
