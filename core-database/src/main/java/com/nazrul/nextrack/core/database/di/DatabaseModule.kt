package com.nazrul.nextrack.core.database.di

import android.content.Context
import androidx.room.Room
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.dao.NetworkDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

import com.nazrul.nextrack.core.database.dao.*

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "nextrack_db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideNetworkDao(database: AppDatabase): NetworkDao = database.networkDao()

    @Provides
    fun provideWorkLogDao(database: AppDatabase): WorkLogDao = database.workLogDao()

    @Provides
    fun provideWalletDao(database: AppDatabase): WalletDao = database.walletDao()

    @Provides
    fun provideTransactionDao(database: AppDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun provideDueDao(database: AppDatabase): DueDao = database.dueDao()

    @Provides
    fun provideNotificationDao(database: AppDatabase): NotificationDao = database.notificationDao()

    @Provides
    fun provideTimelineDao(database: AppDatabase): TimelineDao = database.timelineDao()

    @Provides
    fun provideAnalyticsDao(database: AppDatabase): AnalyticsDao = database.analyticsDao()

    @Provides
    fun provideGoalDao(database: AppDatabase): GoalDao = database.goalDao()
}
