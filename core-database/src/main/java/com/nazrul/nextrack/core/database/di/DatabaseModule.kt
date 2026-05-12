package com.nazrul.nextrack.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.dao.NetworkDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

import com.nazrul.nextrack.core.database.dao.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_12_13 = object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE wallets ADD COLUMN initialBalance REAL NOT NULL DEFAULT 0.0")
        }
    }

    private val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type_date` ON `transactions` (`type`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_amount_date_type` ON `transactions` (`walletId`, `amount`, `date`, `type`)")
        }
    }

    private val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Add new columns
            db.execSQL("ALTER TABLE transactions ADD COLUMN balanceAfter REAL")
            db.execSQL("ALTER TABLE transactions ADD COLUMN merchant TEXT")
            
            // Add new indices
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category` ON `transactions` (`category`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_amount` ON `transactions` (`amount`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_date` ON `transactions` (`walletId`, `date`)")
        }
    }

    private val MIGRATION_15_16 = object : Migration(15, 16) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE wallets ADD COLUMN isRemovable INTEGER NOT NULL DEFAULT 1")
            
            // Check if a Physical wallet exists
            val cursor = db.query("SELECT COUNT(*) FROM wallets WHERE type = 'Physical' OR type = 'PHYSICAL'")
            var count = 0
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0)
            }
            cursor.close()
            
            if (count == 0) {
                // Create a default Physical wallet
                db.execSQL("INSERT INTO wallets (name, type, initialBalance, balance, isDefault, isRemovable) VALUES ('Cash', 'Physical', 0.0, 0.0, 1, 0)")
            } else {
                // Make the existing Physical wallet non-removable
                db.execSQL("UPDATE wallets SET isRemovable = 0 WHERE id = (SELECT id FROM wallets WHERE type = 'Physical' OR type = 'PHYSICAL' LIMIT 1)")
            }
        }
    }

    private val MIGRATION_16_17 = object : Migration(16, 17) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Add Relationship Intelligence columns to network_entities
            db.execSQL("ALTER TABLE network_entities ADD COLUMN interactionCount INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN trustScore REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN responseRate REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN paymentSpeedScore REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN lastContactDate INTEGER")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN relationshipStrength REAL NOT NULL DEFAULT 0.0")

            // Add indexes to network_entities
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_name` ON `network_entities` (`name`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_phone` ON `network_entities` (`phone`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_relationshipType` ON `network_entities` (`relationshipType`)")

            // Add indexes to dues
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_networkEntityId` ON `dues` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_dueDate` ON `dues` (`dueDate`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_type` ON `dues` (`type`)")

            // Add columns and indexes to activity_timeline
            db.execSQL("ALTER TABLE activity_timeline ADD COLUMN networkEntityId INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_timeline_networkEntityId` ON `activity_timeline` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_timeline_timestamp` ON `activity_timeline` (`timestamp`)")
        }
    }

    private val MIGRATION_17_18 = object : Migration(17, 18) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Create FTS table
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `network_entities_fts` USING fts4(content=`network_entities`, `name`, `phone`, `jobTitle`)")
            // Populate FTS table
            db.execSQL("INSERT INTO `network_entities_fts`(`rowid`, `name`, `phone`, `jobTitle`) SELECT `id`, `name`, `phone`, `jobTitle` FROM `network_entities`")
            // Add index for jobTitle
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_jobTitle` ON `network_entities` (`jobTitle`)")
        }
    }

    private val MIGRATION_18_19 = object : Migration(18, 19) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category_date` ON `transactions` (`category`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_amount_date` ON `transactions` (`amount`, `date`)")
        }
    }

    private val MIGRATION_19_20 = object : Migration(19, 20) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_timestamp` ON `notifications` (`timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_isRead` ON `notifications` (`isRead`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_createdAt` ON `goals` (`createdAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING FTS4(`note`, `category`, `merchant`, content=`transactions`)")
            db.execSQL("INSERT INTO transactions_fts(transactions_fts) VALUES('rebuild')")
        }
    }

    private val MIGRATION_20_21 = object : Migration(20, 21) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `pending_sync_actions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `collection` TEXT NOT NULL,
                    `documentId` TEXT NOT NULL,
                    `action` TEXT NOT NULL,
                    `payload` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
            """.trimIndent())
        }
    }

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
            .addMigrations(MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // Initial default wallet for new users
                    db.execSQL("INSERT INTO wallets (name, type, initialBalance, balance, isDefault, isRemovable) VALUES ('Cash', 'Physical', 0.0, 0.0, 1, 0)")
                }
            })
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

    @Provides
    fun providePendingSyncDao(database: AppDatabase): PendingSyncDao = database.pendingSyncDao()
}
