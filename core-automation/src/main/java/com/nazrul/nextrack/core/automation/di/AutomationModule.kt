package com.nazrul.nextrack.core.automation.di

import com.nazrul.nextrack.core.automation.AutomationManager
import com.nazrul.nextrack.core.domain.service.AutomationService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AutomationModule {

    @Binds
    @Singleton
    abstract fun bindAutomationService(
        impl: AutomationManager
    ): AutomationService
}
