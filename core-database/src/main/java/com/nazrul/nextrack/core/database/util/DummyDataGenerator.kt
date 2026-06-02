package com.nazrul.nextrack.core.database.util

import android.util.Log
import androidx.room.withTransaction
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.dao.*
import com.nazrul.nextrack.core.database.entity.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DummyDataGenerator @Inject constructor(
    private val db: AppDatabase,
    private val networkDao: NetworkDao,
    private val walletDao: WalletDao,
    private val transactionDao: TransactionDao,
    private val workLogDao: WorkLogDao,
    private val dueDao: DueDao
) {
    private val TAG = "DummyDataGenerator"

    suspend fun generateAll() = withContext(Dispatchers.IO) {
        Log.d(TAG, "Starting ultra-minimal dummy data generation...")
        try {
            // First, try to clear the database
            Log.d(TAG, "Attempting to clear database tables...")
            try {
                db.clearAllTables()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to clear tables: ${e.message}")
                // If clearing tables fails, it's often due to SQLITE_FULL during WAL growth
                // We'll try to checkpoint anyway to see if it helps
            }
            
            try {
                val sdb = db.openHelper.writableDatabase
                Log.d(TAG, "Truncating WAL and shrinking database file where possible...")
                sdb.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
                // VACUUM is intentionally removed because it requires 2x disk space 
                // and is the primary cause of SQLITE_FULL during dummy data generation.
                // sdb.execSQL("VACUUM") 
            } catch (e: Exception) {
                Log.w(TAG, "Checkpoint failed, but continuing: ${e.message}")
            }

            db.withTransaction {
                Log.d(TAG, "Seeding minimal wallet...")
                val walletIds = seedWallets()
                Log.d(TAG, "Seeding minimal contacts...")
                seedContacts()
                Log.d(TAG, "Seeding minimal work logs...")
                seedWorkLogs()
                Log.d(TAG, "Seeding minimal transactions...")
                seedTransactions(walletIds)
                Log.d(TAG, "Seeding minimal dues...")
                seedDues()
            }
            Log.d(TAG, "Minimal dummy data generation completed successfully.")
        } catch (e: Exception) {
            Log.e(TAG, "Error during dummy data generation: ${e.message}", e)
            throw e
        }
    }

    private suspend fun seedWallets(): List<Long> {
        val wallet = WalletEntity(
            name = "Test Wallet", 
            type = "Physical", 
            balance = 1000, 
            initialBalance = 1000,
            isDefault = true,
            isRemovable = false
        )
        return listOf(walletDao.insertWallet(wallet))
    }

    private suspend fun seedContacts(): List<Long> {
        val entities = (1..3).map {
            NetworkEntity(
                name = "Test Contact $it",
                phone = "0170000000$it",
                relationshipType = "Client",
                createdAt = System.currentTimeMillis()
            )
        }
        networkDao.insertEntities(entities)
        return networkDao.getAllEntityIds()
    }

    private suspend fun seedWorkLogs() {
        val contactIds = networkDao.getAllEntityIds()
        if (contactIds.isEmpty()) return
        val workLogs = (1..2).map {
            WorkLogEntity(
                networkEntityId = contactIds[it % contactIds.size],
                title = "Test Project $it",
                category = "General",
                date = System.currentTimeMillis(),
                status = "Pending"
            )
        }
        workLogDao.insertWorkLogs(workLogs)
    }

    private suspend fun seedTransactions(walletIds: List<Long>) {
        if (walletIds.isEmpty()) return
        val txns = (1..5).map {
            TransactionEntity(
                walletId = walletIds[0],
                amount = 100L,
                type = "Income",
                category = "Miscellaneous",
                note = "Test transaction $it",
                date = System.currentTimeMillis()
            )
        }
        transactionDao.insertTransactions(txns)
    }

    private suspend fun seedDues() {
        val contactIds = networkDao.getAllEntityIds()
        if (contactIds.isEmpty()) return
        val dues = (1..2).map {
            DueEntity(
                networkEntityId = contactIds[it % contactIds.size],
                type = "Receivable",
                totalAmount = 500,
                dueDate = System.currentTimeMillis() + 86400000L,
                status = "Pending",
                notes = "Test due $it"
            )
        }
        
        dues.forEach { due ->
            dueDao.insertDue(due)
        }
    }
}
