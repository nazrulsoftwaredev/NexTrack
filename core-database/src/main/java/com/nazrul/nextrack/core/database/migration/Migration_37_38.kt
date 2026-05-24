package com.nazrul.nextrack.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 37 -> 38: Phase 1 Database Stabilization
 *
 * 1. Convert all REAL money fields to INTEGER (cents) — multiply by 100
 * 2. Add missing Foreign Keys (transactions->network_entities, transactions->work_logs, dues->work_logs)
 * 3. Remove excessive indexes on transactions (keep only critical ones)
 * 4. Rebuild FTS tables
 */
val MIGRATION_37_38 = object : Migration(37, 38) {
    override fun migrate(db: SupportSQLiteDatabase) {
        migrateTransactions(db)
        migrateWallets(db)
        migrateWorkLogs(db)
        migrateDues(db)
        migrateDuePayments(db)
        migrateDueItems(db)
        migrateGoals(db)
        migrateItems(db)
        migrateNetworkEntities(db)
    }

    private fun migrateTransactions(db: SupportSQLiteDatabase) {
        // Clean orphans before adding FKs
        db.execSQL("DELETE FROM transactions WHERE networkEntityId IS NOT NULL AND networkEntityId NOT IN (SELECT id FROM network_entities)")
        db.execSQL("DELETE FROM transactions WHERE workLogId IS NOT NULL AND workLogId NOT IN (SELECT id FROM work_logs)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `transactions_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `walletId` INTEGER NOT NULL,
                `networkEntityId` INTEGER,
                `workLogId` INTEGER,
                `amount` INTEGER NOT NULL,
                `fee` INTEGER NOT NULL DEFAULT 0,
                `balanceAfter` INTEGER,
                `merchant` TEXT,
                `date` INTEGER NOT NULL,
                `category` TEXT NOT NULL,
                `note` TEXT NOT NULL DEFAULT '',
                `type` TEXT NOT NULL,
                `transactionId` TEXT,
                `updatedAt` INTEGER NOT NULL DEFAULT 0,
                `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                `isDeleted` INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(`walletId`) REFERENCES `wallets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`networkEntityId`) REFERENCES `network_entities`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(`workLogId`) REFERENCES `work_logs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `transactions_new` 
            SELECT `id`, `walletId`, `networkEntityId`, `workLogId`,
                CAST(ROUND(`amount` * 100) AS INTEGER),
                CAST(ROUND(`fee` * 100) AS INTEGER),
                CASE WHEN `balanceAfter` IS NULL THEN NULL ELSE CAST(ROUND(`balanceAfter` * 100) AS INTEGER) END,
                `merchant`, `date`, `category`, `note`, `type`, `transactionId`,
                `updatedAt`, `syncState`, `isDeleted`
            FROM `transactions`
        """.trimIndent())

        db.execSQL("DROP TABLE `transactions`")
        db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")

        // Critical indexes only
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId` ON `transactions` (`walletId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_networkEntityId` ON `transactions` (`networkEntityId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_workLogId` ON `transactions` (`workLogId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type_date` ON `transactions` (`type`, `date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_date` ON `transactions` (`walletId`, `date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_isDeleted_date` ON `transactions` (`isDeleted`, `date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId_isDeleted_date` ON `transactions` (`walletId`, `isDeleted`, `date`)")

        // Rebuild FTS
        db.execSQL("DROP TABLE IF EXISTS `transactions_fts`")
        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING FTS4(`note`, `category`, `merchant`, content=`transactions`)")
        db.execSQL("INSERT INTO transactions_fts(transactions_fts) VALUES('rebuild')")

        // Recreate FTS triggers
        db.execSQL("DROP TRIGGER IF EXISTS transactions_ai")
        db.execSQL("DROP TRIGGER IF EXISTS transactions_ad")
        db.execSQL("DROP TRIGGER IF EXISTS transactions_au")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS transactions_ai AFTER INSERT ON transactions BEGIN INSERT INTO transactions_fts(rowid, note, category, merchant) VALUES (new.id, new.note, new.category, new.merchant); END;")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS transactions_ad AFTER DELETE ON transactions BEGIN INSERT INTO transactions_fts(transactions_fts, rowid, note, category, merchant) VALUES ('delete', old.id, old.note, old.category, old.merchant); END;")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS transactions_au AFTER UPDATE ON transactions BEGIN INSERT INTO transactions_fts(transactions_fts, rowid, note, category, merchant) VALUES ('delete', old.id, old.note, old.category, old.merchant); INSERT INTO transactions_fts(rowid, note, category, merchant) VALUES (new.id, new.note, new.category, new.merchant); END;")
    }

    private fun migrateWallets(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `wallets_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `accountNumber` TEXT,
                `initialBalance` INTEGER NOT NULL,
                `balance` INTEGER NOT NULL,
                `isDefault` INTEGER NOT NULL,
                `isRemovable` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL DEFAULT 0,
                `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                `isDeleted` INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `wallets_new`
            SELECT `id`, `name`, `type`, `accountNumber`,
                CAST(ROUND(`initialBalance` * 100) AS INTEGER),
                CAST(ROUND(`balance` * 100) AS INTEGER),
                `isDefault`, `isRemovable`, `createdAt`, `updatedAt`, `syncState`, `isDeleted`
            FROM `wallets`
        """.trimIndent())

        db.execSQL("DROP TABLE `wallets`")
        db.execSQL("ALTER TABLE `wallets_new` RENAME TO `wallets`")
    }

    private fun migrateWorkLogs(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `work_logs_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `networkEntityId` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL DEFAULT '',
                `category` TEXT NOT NULL,
                `location` TEXT NOT NULL DEFAULT '',
                `date` INTEGER NOT NULL,
                `startTime` INTEGER,
                `endTime` INTEGER,
                `income` INTEGER NOT NULL DEFAULT 0,
                `advancePaid` INTEGER NOT NULL DEFAULT 0,
                `expense` INTEGER NOT NULL DEFAULT 0,
                `workerCost` INTEGER NOT NULL DEFAULT 0,
                `equipmentCost` INTEGER NOT NULL DEFAULT 0,
                `transportCost` INTEGER NOT NULL DEFAULT 0,
                `paidAmount` INTEGER NOT NULL DEFAULT 0,
                `status` TEXT NOT NULL,
                `priority` TEXT NOT NULL DEFAULT 'Medium',
                `progress` INTEGER NOT NULL DEFAULT 0,
                `notes` TEXT NOT NULL DEFAULT '',
                `updatedAt` INTEGER NOT NULL DEFAULT 0,
                `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                `isDeleted` INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(`networkEntityId`) REFERENCES `network_entities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `work_logs_new`
            SELECT `id`, `networkEntityId`, `title`, `description`, `category`, `location`,
                `date`, `startTime`, `endTime`,
                CAST(ROUND(`income` * 100) AS INTEGER),
                CAST(ROUND(`advancePaid` * 100) AS INTEGER),
                CAST(ROUND(`expense` * 100) AS INTEGER),
                CAST(ROUND(`workerCost` * 100) AS INTEGER),
                CAST(ROUND(`equipmentCost` * 100) AS INTEGER),
                CAST(ROUND(`transportCost` * 100) AS INTEGER),
                CAST(ROUND(`paidAmount` * 100) AS INTEGER),
                `status`, `priority`, `progress`, `notes`, `updatedAt`, `syncState`, `isDeleted`
            FROM `work_logs`
        """.trimIndent())

        db.execSQL("DROP TABLE `work_logs`")
        db.execSQL("ALTER TABLE `work_logs_new` RENAME TO `work_logs`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_networkEntityId` ON `work_logs` (`networkEntityId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_date` ON `work_logs` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_status` ON `work_logs` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_status_date` ON `work_logs` (`status`, `date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_networkEntityId_date` ON `work_logs` (`networkEntityId`, `date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_logs_isDeleted_date` ON `work_logs` (`isDeleted`, `date`)")

        // Rebuild FTS
        db.execSQL("DROP TABLE IF EXISTS `work_logs_fts`")
        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `work_logs_fts` USING FTS4(`title`, `notes`, `category`, `location`, content=`work_logs`)")
        db.execSQL("INSERT INTO work_logs_fts(work_logs_fts) VALUES('rebuild')")

        db.execSQL("DROP TRIGGER IF EXISTS work_logs_ai")
        db.execSQL("DROP TRIGGER IF EXISTS work_logs_ad")
        db.execSQL("DROP TRIGGER IF EXISTS work_logs_au")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS work_logs_ai AFTER INSERT ON work_logs BEGIN INSERT INTO work_logs_fts(rowid, title, notes, category, location) VALUES (new.id, new.title, new.notes, new.category, new.location); END;")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS work_logs_ad AFTER DELETE ON work_logs BEGIN INSERT INTO work_logs_fts(work_logs_fts, rowid, title, notes, category, location) VALUES ('delete', old.id, old.title, old.notes, old.category, old.location); END;")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS work_logs_au AFTER UPDATE ON work_logs BEGIN INSERT INTO work_logs_fts(work_logs_fts, rowid, title, notes, category, location) VALUES ('delete', old.id, old.title, old.notes, old.category, old.location); INSERT INTO work_logs_fts(rowid, title, notes, category, location) VALUES (new.id, new.title, new.notes, new.category, new.location); END;")
    }

    private fun migrateDues(db: SupportSQLiteDatabase) {
        // Clean orphans for workLogId FK
        db.execSQL("UPDATE dues SET workLogId = NULL WHERE workLogId IS NOT NULL AND workLogId NOT IN (SELECT id FROM work_logs)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `dues_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `networkEntityId` INTEGER NOT NULL,
                `type` TEXT NOT NULL,
                `subType` TEXT,
                `totalAmount` INTEGER NOT NULL,
                `dueDate` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `notes` TEXT NOT NULL DEFAULT '',
                `workLogId` INTEGER,
                `updatedAt` INTEGER NOT NULL DEFAULT 0,
                `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                `isDeleted` INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(`networkEntityId`) REFERENCES `network_entities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`workLogId`) REFERENCES `work_logs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `dues_new`
            SELECT `id`, `networkEntityId`, `type`, `subType`,
                CAST(ROUND(`totalAmount` * 100) AS INTEGER),
                `dueDate`, `status`, `notes`, `workLogId`, `updatedAt`, `syncState`, `isDeleted`
            FROM `dues`
        """.trimIndent())

        db.execSQL("DROP TABLE `dues`")
        db.execSQL("ALTER TABLE `dues_new` RENAME TO `dues`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_networkEntityId` ON `dues` (`networkEntityId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_dueDate` ON `dues` (`dueDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_type` ON `dues` (`type`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_workLogId` ON `dues` (`workLogId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_isDeleted_dueDate` ON `dues` (`isDeleted`, `dueDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dues_status_dueDate` ON `dues` (`status`, `dueDate`)")
    }

    private fun migrateDuePayments(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `due_payments_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `dueId` INTEGER NOT NULL,
                `walletId` INTEGER NOT NULL,
                `amount` INTEGER NOT NULL,
                `paidAt` INTEGER NOT NULL,
                `note` TEXT,
                FOREIGN KEY(`dueId`) REFERENCES `dues`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`walletId`) REFERENCES `wallets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `due_payments_new`
            SELECT `id`, `dueId`, `walletId`,
                CAST(ROUND(`amount` * 100) AS INTEGER),
                `paidAt`, `note`
            FROM `due_payments`
        """.trimIndent())

        db.execSQL("DROP TABLE `due_payments`")
        db.execSQL("ALTER TABLE `due_payments_new` RENAME TO `due_payments`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_payments_dueId` ON `due_payments` (`dueId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_payments_walletId` ON `due_payments` (`walletId`)")
    }

    private fun migrateDueItems(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `due_items_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `dueId` INTEGER NOT NULL,
                `name` TEXT NOT NULL,
                `quantity` REAL NOT NULL DEFAULT 1.0,
                `unitPrice` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                `isPaid` INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(`dueId`) REFERENCES `dues`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `due_items_new`
            SELECT `id`, `dueId`, `name`, `quantity`,
                CAST(ROUND(`unitPrice` * 100) AS INTEGER),
                `addedAt`, `isPaid`
            FROM `due_items`
        """.trimIndent())

        db.execSQL("DROP TABLE `due_items`")
        db.execSQL("ALTER TABLE `due_items_new` RENAME TO `due_items`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_items_dueId` ON `due_items` (`dueId`)")
    }

    private fun migrateGoals(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `goals_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `targetAmount` INTEGER NOT NULL,
                `currentAmount` INTEGER NOT NULL,
                `deadline` INTEGER,
                `createdAt` INTEGER NOT NULL,
                `isCompleted` INTEGER NOT NULL,
                `color` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL DEFAULT 0,
                `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                `isDeleted` INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `goals_new`
            SELECT `id`, `title`,
                CAST(ROUND(`targetAmount` * 100) AS INTEGER),
                CAST(ROUND(`currentAmount` * 100) AS INTEGER),
                `deadline`, `createdAt`, `isCompleted`, `color`, `updatedAt`, `syncState`, `isDeleted`
            FROM `goals`
        """.trimIndent())

        db.execSQL("DROP TABLE `goals`")
        db.execSQL("ALTER TABLE `goals_new` RENAME TO `goals`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_createdAt` ON `goals` (`createdAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
    }

    private fun migrateItems(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `items_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `price` INTEGER NOT NULL,
                `category` TEXT NOT NULL DEFAULT '',
                `createdAt` INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `items_new`
            SELECT `id`, `name`,
                CAST(ROUND(`price` * 100) AS INTEGER),
                `category`, `createdAt`
            FROM `items`
        """.trimIndent())

        db.execSQL("DROP TABLE `items`")
        db.execSQL("ALTER TABLE `items_new` RENAME TO `items`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_items_name` ON `items` (`name`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_items_category` ON `items` (`category`)")
    }

    private fun migrateNetworkEntities(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `network_entities_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `nickname` TEXT,
                `phone` TEXT NOT NULL,
                `whatsapp` TEXT,
                `email` TEXT,
                `photoUrl` TEXT,
                `relationshipType` TEXT NOT NULL,
                `companyName` TEXT,
                `jobTitle` TEXT,
                `businessType` TEXT,
                `serviceNeeded` TEXT,
                `address` TEXT NOT NULL,
                `facebookPage` TEXT,
                `website` TEXT,
                `currentProject` TEXT,
                `projectType` TEXT,
                `eventDate` INTEGER,
                `equipmentInstalled` TEXT,
                `budget` INTEGER,
                `paymentStatus` TEXT,
                `creditLimit` INTEGER,
                `defaultPaymentMethod` TEXT,
                `totalBusinessValue` INTEGER NOT NULL,
                `lastInteraction` INTEGER NOT NULL,
                `trustLevel` INTEGER NOT NULL,
                `interactionCount` INTEGER NOT NULL,
                `trustScore` REAL NOT NULL,
                `responseRate` REAL NOT NULL,
                `paymentSpeedScore` REAL NOT NULL,
                `lastContactDate` INTEGER,
                `relationshipStrength` REAL NOT NULL,
                `notes` TEXT NOT NULL,
                `tags` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL DEFAULT 0,
                `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                `isDeleted` INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `network_entities_new`
            SELECT `id`, `name`, `nickname`, `phone`, `whatsapp`, `email`, `photoUrl`,
                `relationshipType`, `companyName`, `jobTitle`, `businessType`, `serviceNeeded`,
                `address`, `facebookPage`, `website`, `currentProject`, `projectType`,
                `eventDate`, `equipmentInstalled`,
                CASE WHEN `budget` IS NULL THEN NULL ELSE CAST(ROUND(`budget` * 100) AS INTEGER) END,
                `paymentStatus`,
                CASE WHEN `creditLimit` IS NULL THEN NULL ELSE CAST(ROUND(`creditLimit` * 100) AS INTEGER) END,
                `defaultPaymentMethod`,
                CAST(ROUND(`totalBusinessValue` * 100) AS INTEGER),
                `lastInteraction`, `trustLevel`, `interactionCount`, `trustScore`, `responseRate`,
                `paymentSpeedScore`, `lastContactDate`, `relationshipStrength`,
                `notes`, `tags`, `createdAt`, `updatedAt`, `syncState`, `isDeleted`
            FROM `network_entities`
        """.trimIndent())

        db.execSQL("DROP TABLE `network_entities`")
        db.execSQL("ALTER TABLE `network_entities_new` RENAME TO `network_entities`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_name` ON `network_entities` (`name`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_phone` ON `network_entities` (`phone`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_relationshipType` ON `network_entities` (`relationshipType`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_entities_isDeleted` ON `network_entities` (`isDeleted`)")

        // Rebuild FTS
        db.execSQL("DROP TABLE IF EXISTS `network_entities_fts`")
        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `network_entities_fts` USING fts4(content=`network_entities`, `name`, `phone`, `jobTitle`)")
        db.execSQL("INSERT INTO `network_entities_fts`(`rowid`, `name`, `phone`, `jobTitle`) SELECT `id`, `name`, `phone`, `jobTitle` FROM `network_entities`")

        db.execSQL("DROP TRIGGER IF EXISTS network_entities_ai")
        db.execSQL("DROP TRIGGER IF EXISTS network_entities_ad")
        db.execSQL("DROP TRIGGER IF EXISTS network_entities_au")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS network_entities_ai AFTER INSERT ON network_entities BEGIN INSERT INTO network_entities_fts(rowid, name, phone, jobTitle) VALUES (new.id, new.name, new.phone, new.jobTitle); END;")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS network_entities_ad AFTER DELETE ON network_entities BEGIN INSERT INTO network_entities_fts(network_entities_fts, rowid, name, phone, jobTitle) VALUES ('delete', old.id, old.name, old.phone, old.jobTitle); END;")
        db.execSQL("CREATE TRIGGER IF NOT EXISTS network_entities_au AFTER UPDATE ON network_entities BEGIN INSERT INTO network_entities_fts(network_entities_fts, rowid, name, phone, jobTitle) VALUES ('delete', old.id, old.name, old.phone, old.jobTitle); INSERT INTO network_entities_fts(rowid, name, phone, jobTitle) VALUES (new.id, new.name, new.phone, new.jobTitle); END;")
    }
}
