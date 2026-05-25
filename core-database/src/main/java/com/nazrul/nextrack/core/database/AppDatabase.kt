package com.nazrul.nextrack.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.nazrul.nextrack.core.database.dao.*
import com.nazrul.nextrack.core.database.entity.*

@Database(
    entities = [
        NetworkEntity::class,
        WorkLogEntity::class,
        WalletEntity::class,
        TransactionEntity::class,
        DueEntity::class,
        DuePaymentEntity::class,
        DueItemEntity::class,
        NotificationEntity::class,
        TimelineEntity::class,
        AnalyticsEntity::class,
        GoalEntity::class,
        NetworkEntityFts::class,
        TransactionFts::class,
        WorkLogFts::class,
        PendingSyncActionEntity::class,
        ItemEntity::class,
        WorkflowTemplateEntity::class,
        WorkflowStepEntity::class,
        WorkLogStepEntity::class,
        SyncMetadataEntity::class
    ],
    version = 41,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun networkDao(): NetworkDao
    abstract fun workLogDao(): WorkLogDao
    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun dueDao(): DueDao
    abstract fun notificationDao(): NotificationDao
    abstract fun timelineDao(): TimelineDao
    abstract fun analyticsDao(): AnalyticsDao
    abstract fun goalDao(): GoalDao
    abstract fun pendingSyncDao(): PendingSyncDao
    abstract fun itemDao(): ItemDao
    abstract fun workflowDao(): WorkflowDao
    abstract fun workLogStepDao(): WorkLogStepDao
    abstract fun syncMetadataDao(): SyncMetadataDao
}
