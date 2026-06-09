package com.nazrul.nextrack.core.database

import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Runs integrity checks on the database at startup.
 * Detects orphan records, negative balances, and broken sync states.
 */
object DatabaseIntegrityChecker {

    private const val TAG = "DBIntegrity"

    fun check(db: SupportSQLiteDatabase) {
        try {
            checkSqliteIntegrity(db)
            cleanOrphanTransactions(db)
            cleanOrphanDuePayments(db)
            cleanOrphanDueItems(db)
            fixNegativeAmounts(db)
            fixBrokenSyncStates(db)
            fixLegacyBalances(db)
        } catch (e: Exception) {
            Log.e(TAG, "Integrity check failed", e)
        }
    }

    private fun checkSqliteIntegrity(db: SupportSQLiteDatabase) {
        val cursor = db.query("PRAGMA integrity_check")
        if (cursor.moveToFirst()) {
            val result = cursor.getString(0)
            if (result != "ok") {
                Log.e(TAG, "SQLite integrity check FAILED: $result")
            }
        }
        cursor.close()
    }

    private fun cleanOrphanTransactions(db: SupportSQLiteDatabase) {
        val count = db.compileStatement(
            "SELECT COUNT(*) FROM transactions WHERE walletId NOT IN (SELECT id FROM wallets)"
        ).simpleQueryForLong()
        if (count > 0) {
            Log.w(TAG, "Removing $count orphan transactions (missing wallet)")
            db.execSQL("DELETE FROM transactions WHERE walletId NOT IN (SELECT id FROM wallets)")
        }
    }

    private fun cleanOrphanDuePayments(db: SupportSQLiteDatabase) {
        val count = db.compileStatement(
            "SELECT COUNT(*) FROM due_payments WHERE dueId NOT IN (SELECT id FROM dues)"
        ).simpleQueryForLong()
        if (count > 0) {
            Log.w(TAG, "Removing $count orphan due_payments")
            db.execSQL("DELETE FROM due_payments WHERE dueId NOT IN (SELECT id FROM dues)")
        }
    }

    private fun cleanOrphanDueItems(db: SupportSQLiteDatabase) {
        val count = db.compileStatement(
            "SELECT COUNT(*) FROM due_items WHERE dueId NOT IN (SELECT id FROM dues)"
        ).simpleQueryForLong()
        if (count > 0) {
            Log.w(TAG, "Removing $count orphan due_items")
            db.execSQL("DELETE FROM due_items WHERE dueId NOT IN (SELECT id FROM dues)")
        }
    }

    private fun fixNegativeAmounts(db: SupportSQLiteDatabase) {
        val count = db.compileStatement(
            "SELECT COUNT(*) FROM transactions WHERE amount < 0"
        ).simpleQueryForLong()
        if (count > 0) {
            Log.w(TAG, "Fixing $count transactions with negative amounts")
            db.execSQL("UPDATE transactions SET amount = ABS(amount) WHERE amount < 0")
        }
    }

    private fun fixBrokenSyncStates(db: SupportSQLiteDatabase) {
        val validStates = "'SYNCED','PENDING','FAILED'"
        val tables = listOf("transactions", "wallets", "work_logs", "dues", "network_entities", "goals")
        for (table in tables) {
            db.execSQL("UPDATE $table SET syncState = 'PENDING' WHERE syncState NOT IN ($validStates)")
        }
    }

    private fun fixLegacyBalances(db: SupportSQLiteDatabase) {
        // Bulk migration: If a wallet has a balance but no initialBalance and no transactions,
        // it means it's a legacy wallet whose balance was set manually or before transaction tracking.
        // We move 'balance' to 'initialBalance' so it becomes the new starting point.
        db.execSQL("""
            UPDATE wallets 
            SET initialBalance = balance, 
                updatedAt = ${System.currentTimeMillis()}
            WHERE initialBalance = 0 AND balance != 0 
            AND id NOT IN (SELECT DISTINCT walletId FROM transactions WHERE isDeleted = 0)
        """)
    }
}
