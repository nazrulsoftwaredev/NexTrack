package com.nazrul.nextrack.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.DatabaseIntegrityChecker
import com.nazrul.nextrack.core.database.dao.NetworkDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

import com.nazrul.nextrack.core.database.dao.*
import com.nazrul.nextrack.core.database.migration.MIGRATION_37_38
import com.nazrul.nextrack.core.database.migration.MIGRATION_38_39
import com.nazrul.nextrack.core.database.migration.MIGRATION_39_40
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

    private val MIGRATION_22_23 = object : Migration(22, 23) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `items` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `price` REAL NOT NULL,
                    `category` TEXT NOT NULL DEFAULT '',
                    `createdAt` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_items_name` ON `items` (`name`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_items_category` ON `items` (`category`)")
        }
    }

    private val MIGRATION_21_22 = object : Migration(21, 22) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Recreate work_logs without FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `work_logs_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `networkEntityId` INTEGER NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL DEFAULT '', `category` TEXT NOT NULL, `location` TEXT NOT NULL DEFAULT '', `date` INTEGER NOT NULL, `startTime` INTEGER, `endTime` INTEGER, `income` REAL NOT NULL DEFAULT 0.0, `advancePaid` REAL NOT NULL DEFAULT 0.0, `expense` REAL NOT NULL DEFAULT 0.0, `workerCost` REAL NOT NULL DEFAULT 0.0, `equipmentCost` REAL NOT NULL DEFAULT 0.0, `transportCost` REAL NOT NULL DEFAULT 0.0, `status` TEXT NOT NULL, `priority` TEXT NOT NULL DEFAULT 'Medium', `progress` INTEGER NOT NULL DEFAULT 0, `notes` TEXT NOT NULL DEFAULT '')")
            db.execSQL("INSERT INTO `work_logs_new` SELECT * FROM `work_logs`")
            db.execSQL("DROP TABLE `work_logs`")
            db.execSQL("ALTER TABLE `work_logs_new` RENAME TO `work_logs`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_networkEntityId` ON `work_logs` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_date` ON `work_logs` (`date`)")

            // Recreate dues without FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `dues_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `networkEntityId` INTEGER NOT NULL, `type` TEXT NOT NULL, `totalAmount` REAL NOT NULL, `dueDate` INTEGER NOT NULL, `status` TEXT NOT NULL, `notes` TEXT NOT NULL DEFAULT '')")
            db.execSQL("INSERT INTO `dues_new` SELECT * FROM `dues`")
            db.execSQL("DROP TABLE `dues`")
            db.execSQL("ALTER TABLE `dues_new` RENAME TO `dues`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_networkEntityId` ON `dues` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_dueDate` ON `dues` (`dueDate`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_type` ON `dues` (`type`)")

            // Recreate due_payments without FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `due_payments_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dueId` INTEGER NOT NULL, `walletId` INTEGER NOT NULL, `amount` REAL NOT NULL, `paidAt` INTEGER NOT NULL, `note` TEXT)")
            db.execSQL("INSERT INTO `due_payments_new` SELECT * FROM `due_payments`")
            db.execSQL("DROP TABLE `due_payments`")
            db.execSQL("ALTER TABLE `due_payments_new` RENAME TO `due_payments`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_payments_dueId` ON `due_payments` (`dueId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_payments_walletId` ON `due_payments` (`walletId`)")

            // Recreate due_items without FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `due_items_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dueId` INTEGER NOT NULL, `name` TEXT NOT NULL, `quantity` REAL NOT NULL DEFAULT 1.0, `unitPrice` REAL NOT NULL, `addedAt` INTEGER NOT NULL, `isPaid` INTEGER NOT NULL DEFAULT 0)")
            db.execSQL("INSERT INTO `due_items_new` SELECT * FROM `due_items`")
            db.execSQL("DROP TABLE `due_items`")
            db.execSQL("ALTER TABLE `due_items_new` RENAME TO `due_items`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_items_dueId` ON `due_items` (`dueId`)")

            // Recreate transactions without FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `transactions_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `walletId` INTEGER NOT NULL, `networkEntityId` INTEGER, `workLogId` INTEGER, `amount` REAL NOT NULL, `fee` REAL NOT NULL DEFAULT 0.0, `balanceAfter` REAL, `merchant` TEXT, `date` INTEGER NOT NULL, `category` TEXT NOT NULL, `note` TEXT NOT NULL DEFAULT '', `type` TEXT NOT NULL, `transactionId` TEXT)")
            db.execSQL("INSERT INTO `transactions_new` SELECT `id`, `walletId`, `networkEntityId`, `workLogId`, `amount`, `fee`, `balanceAfter`, `merchant`, `date`, `category`, `note`, `type`, `transactionId` FROM `transactions`")
            db.execSQL("DROP TABLE `transactions`")
            db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId` ON `transactions` (`walletId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_networkEntityId` ON `transactions` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_workLogId` ON `transactions` (`workLogId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category` ON `transactions` (`category`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_amount` ON `transactions` (`amount`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type_date` ON `transactions` (`type`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_date` ON `transactions` (`walletId`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category_date` ON `transactions` (`category`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_amount_date` ON `transactions` (`amount`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_amount_date_type` ON `transactions` (`walletId`, `amount`, `date`, `type`)")
            // Rebuild FTS
            db.execSQL("DROP TABLE IF EXISTS `transactions_fts`")
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING FTS4(`note`, `category`, `merchant`, content=`transactions`)")
            db.execSQL("INSERT INTO transactions_fts(transactions_fts) VALUES('rebuild')")
        }
    }

    private val MIGRATION_23_24 = object : Migration(23, 24) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `workflow_templates` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                    `name` TEXT NOT NULL, 
                    `category` TEXT NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_workflow_templates_category` ON `workflow_templates` (`category`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `workflow_steps` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                    `templateId` INTEGER NOT NULL, 
                    `title` TEXT NOT NULL, 
                    `description` TEXT NOT NULL DEFAULT '', 
                    `stepOrder` INTEGER NOT NULL,
                    FOREIGN KEY(`templateId`) REFERENCES `workflow_templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_workflow_steps_templateId` ON `workflow_steps` (`templateId`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `work_log_steps` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                    `workLogId` INTEGER NOT NULL, 
                    `title` TEXT NOT NULL, 
                    `description` TEXT NOT NULL DEFAULT '', 
                    `stepOrder` INTEGER NOT NULL, 
                    `isCompleted` INTEGER NOT NULL DEFAULT 0, 
                    `completedAt` INTEGER,
                    FOREIGN KEY(`workLogId`) REFERENCES `work_logs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_log_steps_workLogId` ON `work_log_steps` (`workLogId`)")
        }
    }

    private val MIGRATION_24_25 = object : Migration(24, 25) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE work_logs ADD COLUMN paidAmount REAL NOT NULL DEFAULT 0.0")
        }
    }

    private val MIGRATION_25_26 = object : Migration(25, 26) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // New indexes for enterprise-scale queries
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_status` ON `work_logs` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_category` ON `work_logs` (`category`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_priority` ON `work_logs` (`priority`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_status_date` ON `work_logs` (`status`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_networkEntityId_date` ON `work_logs` (`networkEntityId`, `date`)")
            // FTS table for full-text search
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `work_logs_fts` USING FTS4(`title`, `notes`, `category`, `location`, content=`work_logs`)")
            db.execSQL("INSERT INTO work_logs_fts(work_logs_fts) VALUES('rebuild')")
            // Add workLogId to dues for linking due payments back to projects
            db.execSQL("ALTER TABLE dues ADD COLUMN workLogId INTEGER DEFAULT NULL")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_workLogId` ON `dues` (`workLogId`)")
        }
    }

    private val MIGRATION_26_27 = object : Migration(26, 27) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `analytics_cache` (
                    `key` TEXT NOT NULL,
                    `value` TEXT NOT NULL,
                    `lastUpdated` INTEGER NOT NULL,
                    PRIMARY KEY(`key`)
                )
            """.trimIndent())
        }
    }

    private val MIGRATION_27_28 = object : Migration(27, 28) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE dues ADD COLUMN subType TEXT DEFAULT NULL")
        }
    }

    private val MIGRATION_28_29 = object : Migration(28, 29) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE wallets ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
        }
    }

    private val MIGRATION_29_30 = object : Migration(29, 30) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Cleanup workflow_templates (keep one per category, delete others and their steps)
            db.execSQL("""
                DELETE FROM workflow_templates 
                WHERE id NOT IN (
                    SELECT MIN(id) FROM workflow_templates GROUP BY LOWER(category)
                )
            """)

            // 2. Cleanup workflow_steps (keep one per templateId + title)
            db.execSQL("""
                DELETE FROM workflow_steps 
                WHERE id NOT IN (
                    SELECT MIN(id) FROM workflow_steps GROUP BY templateId, LOWER(title)
                )
            """)

            // 3. Cleanup work_log_steps (keep one per workLogId + title)
            db.execSQL("""
                DELETE FROM work_log_steps 
                WHERE id NOT IN (
                    SELECT MIN(id) FROM work_log_steps GROUP BY workLogId, LOWER(title)
                )
            """)

            // 4. Create unique indices
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_workflow_steps_templateId_title` ON `workflow_steps` (`templateId`, `title`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_work_log_steps_workLogId_title` ON `work_log_steps` (`workLogId`, `title`)")
        }
    }

    private val MIGRATION_30_31 = object : Migration(30, 31) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Add sync metadata to all syncable tables
            db.execSQL("ALTER TABLE wallets ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE wallets ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
            db.execSQL("ALTER TABLE transactions ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE transactions ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
            db.execSQL("ALTER TABLE work_logs ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE work_logs ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
            db.execSQL("ALTER TABLE dues ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE dues ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
            db.execSQL("ALTER TABLE goals ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE goals ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
        }
    }

    private val MIGRATION_31_32 = object : Migration(31, 32) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Clean orphaned records before adding FK constraints
            db.execSQL("DELETE FROM transactions WHERE walletId NOT IN (SELECT id FROM wallets)")
            db.execSQL("DELETE FROM dues WHERE networkEntityId NOT IN (SELECT id FROM network_entities)")
            db.execSQL("DELETE FROM due_payments WHERE dueId NOT IN (SELECT id FROM dues)")
            db.execSQL("DELETE FROM due_payments WHERE walletId NOT IN (SELECT id FROM wallets)")
            db.execSQL("DELETE FROM due_items WHERE dueId NOT IN (SELECT id FROM dues)")
            db.execSQL("DELETE FROM work_logs WHERE networkEntityId NOT IN (SELECT id FROM network_entities)")

            // Recreate transactions with FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `transactions_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `walletId` INTEGER NOT NULL, `networkEntityId` INTEGER, `workLogId` INTEGER, `amount` REAL NOT NULL, `fee` REAL NOT NULL DEFAULT 0.0, `balanceAfter` REAL, `merchant` TEXT, `date` INTEGER NOT NULL, `category` TEXT NOT NULL, `note` TEXT NOT NULL DEFAULT '', `type` TEXT NOT NULL, `transactionId` TEXT, `updatedAt` INTEGER NOT NULL DEFAULT 0, `syncState` TEXT NOT NULL DEFAULT 'SYNCED', FOREIGN KEY(`walletId`) REFERENCES `wallets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            db.execSQL("INSERT INTO `transactions_new` SELECT `id`, `walletId`, `networkEntityId`, `workLogId`, `amount`, `fee`, `balanceAfter`, `merchant`, `date`, `category`, `note`, `type`, `transactionId`, `updatedAt`, `syncState` FROM `transactions`")
            db.execSQL("DROP TABLE `transactions`")
            db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId` ON `transactions` (`walletId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_networkEntityId` ON `transactions` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_workLogId` ON `transactions` (`workLogId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category` ON `transactions` (`category`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_amount` ON `transactions` (`amount`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type_date` ON `transactions` (`type`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_date` ON `transactions` (`walletId`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category_date` ON `transactions` (`category`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_amount_date` ON `transactions` (`amount`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_amount_date_type` ON `transactions` (`walletId`, `amount`, `date`, `type`)")
            // Rebuild FTS
            db.execSQL("DROP TABLE IF EXISTS `transactions_fts`")
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING FTS4(`note`, `category`, `merchant`, content=`transactions`)")
            db.execSQL("INSERT INTO transactions_fts(transactions_fts) VALUES('rebuild')")

            // Recreate dues with FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `dues_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `networkEntityId` INTEGER NOT NULL, `type` TEXT NOT NULL, `subType` TEXT, `totalAmount` REAL NOT NULL, `dueDate` INTEGER NOT NULL, `status` TEXT NOT NULL, `notes` TEXT NOT NULL DEFAULT '', `workLogId` INTEGER, `updatedAt` INTEGER NOT NULL DEFAULT 0, `syncState` TEXT NOT NULL DEFAULT 'SYNCED', FOREIGN KEY(`networkEntityId`) REFERENCES `network_entities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            db.execSQL("INSERT INTO `dues_new` SELECT `id`, `networkEntityId`, `type`, `subType`, `totalAmount`, `dueDate`, `status`, `notes`, `workLogId`, `updatedAt`, `syncState` FROM `dues`")
            db.execSQL("DROP TABLE `dues`")
            db.execSQL("ALTER TABLE `dues_new` RENAME TO `dues`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_networkEntityId` ON `dues` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_dueDate` ON `dues` (`dueDate`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_type` ON `dues` (`type`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_workLogId` ON `dues` (`workLogId`)")

            // Recreate due_payments with FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `due_payments_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dueId` INTEGER NOT NULL, `walletId` INTEGER NOT NULL, `amount` REAL NOT NULL, `paidAt` INTEGER NOT NULL, `note` TEXT, FOREIGN KEY(`dueId`) REFERENCES `dues`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`walletId`) REFERENCES `wallets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            db.execSQL("INSERT INTO `due_payments_new` SELECT * FROM `due_payments`")
            db.execSQL("DROP TABLE `due_payments`")
            db.execSQL("ALTER TABLE `due_payments_new` RENAME TO `due_payments`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_payments_dueId` ON `due_payments` (`dueId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_payments_walletId` ON `due_payments` (`walletId`)")

            // Recreate due_items with FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `due_items_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dueId` INTEGER NOT NULL, `name` TEXT NOT NULL, `quantity` REAL NOT NULL DEFAULT 1.0, `unitPrice` REAL NOT NULL, `addedAt` INTEGER NOT NULL, `isPaid` INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(`dueId`) REFERENCES `dues`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            db.execSQL("INSERT INTO `due_items_new` SELECT * FROM `due_items`")
            db.execSQL("DROP TABLE `due_items`")
            db.execSQL("ALTER TABLE `due_items_new` RENAME TO `due_items`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_items_dueId` ON `due_items` (`dueId`)")

            // Recreate work_logs with FK
            db.execSQL("CREATE TABLE IF NOT EXISTS `work_logs_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `networkEntityId` INTEGER NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL DEFAULT '', `category` TEXT NOT NULL, `location` TEXT NOT NULL DEFAULT '', `date` INTEGER NOT NULL, `startTime` INTEGER, `endTime` INTEGER, `income` REAL NOT NULL DEFAULT 0.0, `advancePaid` REAL NOT NULL DEFAULT 0.0, `expense` REAL NOT NULL DEFAULT 0.0, `workerCost` REAL NOT NULL DEFAULT 0.0, `equipmentCost` REAL NOT NULL DEFAULT 0.0, `transportCost` REAL NOT NULL DEFAULT 0.0, `paidAmount` REAL NOT NULL DEFAULT 0.0, `status` TEXT NOT NULL, `priority` TEXT NOT NULL DEFAULT 'Medium', `progress` INTEGER NOT NULL DEFAULT 0, `notes` TEXT NOT NULL DEFAULT '', `updatedAt` INTEGER NOT NULL DEFAULT 0, `syncState` TEXT NOT NULL DEFAULT 'SYNCED', FOREIGN KEY(`networkEntityId`) REFERENCES `network_entities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            db.execSQL("INSERT INTO `work_logs_new` SELECT `id`, `networkEntityId`, `title`, `description`, `category`, `location`, `date`, `startTime`, `endTime`, `income`, `advancePaid`, `expense`, `workerCost`, `equipmentCost`, `transportCost`, `paidAmount`, `status`, `priority`, `progress`, `notes`, `updatedAt`, `syncState` FROM `work_logs`")
            db.execSQL("DROP TABLE `work_logs`")
            db.execSQL("ALTER TABLE `work_logs_new` RENAME TO `work_logs`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_networkEntityId` ON `work_logs` (`networkEntityId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_date` ON `work_logs` (`date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_status` ON `work_logs` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_category` ON `work_logs` (`category`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_priority` ON `work_logs` (`priority`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_status_date` ON `work_logs` (`status`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_networkEntityId_date` ON `work_logs` (`networkEntityId`, `date`)")
            // Rebuild work_logs FTS
            db.execSQL("DROP TABLE IF EXISTS `work_logs_fts`")
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `work_logs_fts` USING FTS4(`title`, `notes`, `category`, `location`, content=`work_logs`)")
            db.execSQL("INSERT INTO work_logs_fts(work_logs_fts) VALUES('rebuild')")

            // Fix network_entities defaults (updatedAt/syncState had wrong defaults from ALTER TABLE)
            db.execSQL("ALTER TABLE network_entities RENAME TO network_entities_old")
            db.execSQL("CREATE TABLE IF NOT EXISTS `network_entities` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `nickname` TEXT, `phone` TEXT NOT NULL, `whatsapp` TEXT, `email` TEXT, `photoUrl` TEXT, `relationshipType` TEXT NOT NULL, `companyName` TEXT, `jobTitle` TEXT, `businessType` TEXT, `serviceNeeded` TEXT, `address` TEXT NOT NULL, `facebookPage` TEXT, `website` TEXT, `currentProject` TEXT, `projectType` TEXT, `eventDate` INTEGER, `equipmentInstalled` TEXT, `budget` REAL, `paymentStatus` TEXT, `creditLimit` REAL, `defaultPaymentMethod` TEXT, `totalBusinessValue` REAL NOT NULL, `lastInteraction` INTEGER NOT NULL, `trustLevel` INTEGER NOT NULL, `interactionCount` INTEGER NOT NULL, `trustScore` REAL NOT NULL, `responseRate` REAL NOT NULL, `paymentSpeedScore` REAL NOT NULL, `lastContactDate` INTEGER, `relationshipStrength` REAL NOT NULL, `notes` TEXT NOT NULL, `tags` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL DEFAULT 0, `syncState` TEXT NOT NULL DEFAULT 'SYNCED')")
            db.execSQL("INSERT INTO `network_entities` SELECT `id`, `name`, `nickname`, `phone`, `whatsapp`, `email`, `photoUrl`, `relationshipType`, `companyName`, `jobTitle`, `businessType`, `serviceNeeded`, `address`, `facebookPage`, `website`, `currentProject`, `projectType`, `eventDate`, `equipmentInstalled`, `budget`, `paymentStatus`, `creditLimit`, `defaultPaymentMethod`, `totalBusinessValue`, `lastInteraction`, `trustLevel`, `interactionCount`, `trustScore`, `responseRate`, `paymentSpeedScore`, `lastContactDate`, `relationshipStrength`, `notes`, `tags`, `createdAt`, `updatedAt`, `syncState` FROM `network_entities_old`")
            db.execSQL("DROP TABLE `network_entities_old`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_name` ON `network_entities` (`name`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_phone` ON `network_entities` (`phone`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_relationshipType` ON `network_entities` (`relationshipType`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_jobTitle` ON `network_entities` (`jobTitle`)")
            db.execSQL("DROP TABLE IF EXISTS `network_entities_fts`")
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `network_entities_fts` USING fts4(content=`network_entities`, `name`, `phone`, `jobTitle`)")
            db.execSQL("INSERT INTO `network_entities_fts`(`rowid`, `name`, `phone`, `jobTitle`) SELECT `id`, `name`, `phone`, `jobTitle` FROM `network_entities`")

            // Fix wallets defaults
            db.execSQL("ALTER TABLE wallets RENAME TO wallets_old")
            db.execSQL("CREATE TABLE IF NOT EXISTS `wallets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `accountNumber` TEXT, `initialBalance` REAL NOT NULL, `balance` REAL NOT NULL, `isDefault` INTEGER NOT NULL, `isRemovable` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL DEFAULT 0, `syncState` TEXT NOT NULL DEFAULT 'SYNCED')")
            db.execSQL("INSERT INTO `wallets` SELECT `id`, `name`, `type`, `accountNumber`, `initialBalance`, `balance`, `isDefault`, `isRemovable`, `createdAt`, `updatedAt`, `syncState` FROM `wallets_old`")
            db.execSQL("DROP TABLE `wallets_old`")

            // Fix goals defaults
            db.execSQL("ALTER TABLE goals RENAME TO goals_old")
            db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `targetAmount` REAL NOT NULL, `currentAmount` REAL NOT NULL, `deadline` INTEGER, `createdAt` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `color` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL DEFAULT 0, `syncState` TEXT NOT NULL DEFAULT 'SYNCED')")
            db.execSQL("INSERT INTO `goals` SELECT `id`, `title`, `targetAmount`, `currentAmount`, `deadline`, `createdAt`, `isCompleted`, `color`, `updatedAt`, `syncState` FROM `goals_old`")
            db.execSQL("DROP TABLE `goals_old`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_createdAt` ON `goals` (`createdAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
        }
    }

    private val MIGRATION_32_33 = object : Migration(32, 33) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE wallets ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE transactions ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE work_logs ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE dues ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE network_entities ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE goals ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
        }
    }

    private val MIGRATION_33_34 = object : Migration(33, 34) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // FTS triggers for transactions_fts
            db.execSQL("CREATE TRIGGER IF NOT EXISTS transactions_ai AFTER INSERT ON transactions BEGIN INSERT INTO transactions_fts(rowid, note, category, merchant) VALUES (new.id, new.note, new.category, new.merchant); END;")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS transactions_ad AFTER DELETE ON transactions BEGIN INSERT INTO transactions_fts(transactions_fts, rowid, note, category, merchant) VALUES ('delete', old.id, old.note, old.category, old.merchant); END;")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS transactions_au AFTER UPDATE ON transactions BEGIN INSERT INTO transactions_fts(transactions_fts, rowid, note, category, merchant) VALUES ('delete', old.id, old.note, old.category, old.merchant); INSERT INTO transactions_fts(rowid, note, category, merchant) VALUES (new.id, new.note, new.category, new.merchant); END;")

            // FTS triggers for network_entities_fts
            db.execSQL("CREATE TRIGGER IF NOT EXISTS network_entities_ai AFTER INSERT ON network_entities BEGIN INSERT INTO network_entities_fts(rowid, name, phone, jobTitle) VALUES (new.id, new.name, new.phone, new.jobTitle); END;")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS network_entities_ad AFTER DELETE ON network_entities BEGIN INSERT INTO network_entities_fts(network_entities_fts, rowid, name, phone, jobTitle) VALUES ('delete', old.id, old.name, old.phone, old.jobTitle); END;")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS network_entities_au AFTER UPDATE ON network_entities BEGIN INSERT INTO network_entities_fts(network_entities_fts, rowid, name, phone, jobTitle) VALUES ('delete', old.id, old.name, old.phone, old.jobTitle); INSERT INTO network_entities_fts(rowid, name, phone, jobTitle) VALUES (new.id, new.name, new.phone, new.jobTitle); END;")

            // FTS triggers for work_logs_fts
            db.execSQL("CREATE TRIGGER IF NOT EXISTS work_logs_ai AFTER INSERT ON work_logs BEGIN INSERT INTO work_logs_fts(rowid, title, notes, category, location) VALUES (new.id, new.notes, new.category, new.location, new.title); END;")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS work_logs_ad AFTER DELETE ON work_logs BEGIN INSERT INTO work_logs_fts(work_logs_fts, rowid, title, notes, category, location) VALUES ('delete', old.id, old.notes, old.category, old.location, old.title); END;")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS work_logs_au AFTER UPDATE ON work_logs BEGIN INSERT INTO work_logs_fts(work_logs_fts, rowid, title, notes, category, location) VALUES ('delete', old.id, old.notes, old.category, old.location, old.title); INSERT INTO work_logs_fts(rowid, title, notes, category, location) VALUES (new.id, new.notes, new.category, new.location, new.title); END;")

            // Rebuild all FTS tables to ensure consistency
            db.execSQL("INSERT INTO transactions_fts(transactions_fts) VALUES('rebuild')")
            db.execSQL("INSERT INTO network_entities_fts(network_entities_fts) VALUES('rebuild')")
            db.execSQL("INSERT INTO work_logs_fts(work_logs_fts) VALUES('rebuild')")
        }
    }

    private val MIGRATION_34_35 = object : Migration(34, 35) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Composite indices for soft-delete filtered queries
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_isDeleted_date` ON `transactions` (`isDeleted`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_isDeleted_date` ON `transactions` (`walletId`, `isDeleted`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_isDeleted_date` ON `work_logs` (`isDeleted`, `date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_isDeleted_dueDate` ON `dues` (`isDeleted`, `dueDate`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_status_dueDate` ON `dues` (`status`, `dueDate`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_isDeleted` ON `network_entities` (`isDeleted`)")
        }
    }

    private val MIGRATION_35_36 = object : Migration(35, 36) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // No-op migration to fill the gap
        }
    }

    private val MIGRATION_36_37 = object : Migration(36, 37) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Create sync_metadata table
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `sync_metadata` (
                    `collection` TEXT NOT NULL PRIMARY KEY,
                    `lastSyncTimestamp` INTEGER NOT NULL DEFAULT 0,
                    `lastSuccessfulUpload` INTEGER NOT NULL DEFAULT 0,
                    `lastSuccessfulDownload` INTEGER NOT NULL DEFAULT 0,
                    `documentCount` INTEGER NOT NULL DEFAULT 0,
                    `lastError` TEXT,
                    `lastErrorTimestamp` INTEGER
                )
            """.trimIndent())

            // Recreate pending_sync_actions with new columns
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `pending_sync_actions_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `collection` TEXT NOT NULL,
                    `documentId` TEXT NOT NULL,
                    `action` TEXT NOT NULL,
                    `payload` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `retryCount` INTEGER NOT NULL DEFAULT 0,
                    `maxRetries` INTEGER NOT NULL DEFAULT 5,
                    `nextRetryAt` INTEGER NOT NULL DEFAULT 0,
                    `lastError` TEXT,
                    `status` TEXT NOT NULL DEFAULT 'PENDING'
                )
            """.trimIndent())
            db.execSQL("INSERT INTO `pending_sync_actions_new` (`id`, `collection`, `documentId`, `action`, `payload`, `createdAt`) SELECT `id`, `collection`, `documentId`, `action`, `payload`, `createdAt` FROM `pending_sync_actions`")
            db.execSQL("DROP TABLE `pending_sync_actions`")
            db.execSQL("ALTER TABLE `pending_sync_actions_new` RENAME TO `pending_sync_actions`")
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
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .addMigrations(
                MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16,
                MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20,
                MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24,
                MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28,
                MIGRATION_28_29, MIGRATION_29_30, MIGRATION_30_31, MIGRATION_31_32,
                MIGRATION_32_33, MIGRATION_33_34, MIGRATION_34_35, MIGRATION_35_36, 
                MIGRATION_36_37, MIGRATION_37_38, MIGRATION_38_39, MIGRATION_39_40
            )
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

    @Provides
    fun provideItemDao(database: AppDatabase): ItemDao = database.itemDao()

    @Provides
    fun provideWorkflowDao(database: AppDatabase): WorkflowDao = database.workflowDao()

    @Provides
    fun provideWorkLogStepDao(database: AppDatabase): WorkLogStepDao = database.workLogStepDao()

    @Provides
    fun provideSyncMetadataDao(database: AppDatabase): SyncMetadataDao = database.syncMetadataDao()
}
