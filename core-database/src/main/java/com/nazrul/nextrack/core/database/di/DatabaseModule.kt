package com.nazrul.nextrack.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.DatabaseIntegrityChecker
import com.nazrul.nextrack.core.database.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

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
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .fallbackToDestructiveMigration()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    db.execSQL("INSERT INTO wallets (name, type, initialBalance, balance, isDefault, isRemovable, createdAt) VALUES ('Cash', 'Physical', 0, 0, 1, 0, ${System.currentTimeMillis()})")
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    DatabaseIntegrityChecker.check(db)
                }
            })
            .build()
    }

    @Provides fun provideNetworkDao(db: AppDatabase): NetworkDao = db.networkDao()
    @Provides fun provideWorkLogDao(db: AppDatabase): WorkLogDao = db.workLogDao()
    @Provides fun provideWalletDao(db: AppDatabase): WalletDao = db.walletDao()
    @Provides fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideDueDao(db: AppDatabase): DueDao = db.dueDao()
    @Provides fun provideNotificationDao(db: AppDatabase): NotificationDao = db.notificationDao()
    @Provides fun provideTimelineDao(db: AppDatabase): TimelineDao = db.timelineDao()
    @Provides fun provideAnalyticsDao(db: AppDatabase): AnalyticsDao = db.analyticsDao()
    @Provides fun provideGoalDao(db: AppDatabase): GoalDao = db.goalDao()
    @Provides fun providePendingSyncDao(db: AppDatabase): PendingSyncDao = db.pendingSyncDao()
    @Provides fun provideItemDao(db: AppDatabase): ItemDao = db.itemDao()
    @Provides fun provideWorkflowDao(db: AppDatabase): WorkflowDao = db.workflowDao()
    @Provides fun provideWorkLogStepDao(db: AppDatabase): WorkLogStepDao = db.workLogStepDao()
    @Provides fun provideSyncMetadataDao(db: AppDatabase): SyncMetadataDao = db.syncMetadataDao()
}
