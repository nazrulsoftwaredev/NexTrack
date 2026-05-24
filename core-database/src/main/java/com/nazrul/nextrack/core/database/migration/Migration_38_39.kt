package com.nazrul.nextrack.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_38_39 = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Add columns to work_log_steps
        db.execSQL("ALTER TABLE work_log_steps ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE work_log_steps ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
        db.execSQL("ALTER TABLE work_log_steps ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
        
        // Add index for isDeleted and workLogId
        db.execSQL("CREATE INDEX IF NOT EXISTS index_work_log_steps_isDeleted_workLogId ON work_log_steps(isDeleted, workLogId)")
    }
}
