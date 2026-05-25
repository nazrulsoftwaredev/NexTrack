package com.nazrul.nextrack.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_39_40 = object : Migration(39, 40) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Idempotent migration: Check if columns exist before adding
        val cursor = db.query("PRAGMA table_info(work_log_steps)")
        val columns = mutableListOf<String>()
        while (cursor.moveToNext()) {
            columns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
        cursor.close()

        if (!columns.contains("updatedAt")) {
            db.execSQL("ALTER TABLE work_log_steps ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        }
        if (!columns.contains("syncState")) {
            db.execSQL("ALTER TABLE work_log_steps ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'")
        }
        if (!columns.contains("isDeleted")) {
            db.execSQL("ALTER TABLE work_log_steps ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
        }
        
        // Add index for isDeleted and workLogId
        db.execSQL("CREATE INDEX IF NOT EXISTS index_work_log_steps_isDeleted_workLogId ON work_log_steps(isDeleted, workLogId)")
    }
}
