package com.nazrul.nextrack.core.data.repository

import androidx.room.withTransaction
import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.domain.model.BackupData
import com.nazrul.nextrack.core.domain.repository.BackupRepository
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    private val database: AppDatabase
) : BackupRepository {

    override suspend fun restoreData(backupData: BackupData) {
        database.withTransaction {
            clearAllData()
            
            val networkDao = database.networkDao()
            val workLogDao = database.workLogDao()
            val walletDao = database.walletDao()
            val transactionDao = database.transactionDao()
            val dueDao = database.dueDao()
            val timelineDao = database.timelineDao()

            backupData.networkEntities.forEach { networkDao.insertEntity(it.toEntity()) }
            backupData.wallets.forEach { walletDao.insertWallet(it.toEntity()) }
            backupData.workLogs.forEach { workLogDao.insertWorkLog(it.toEntity()) }
            backupData.transactions.forEach { transactionDao.insertTransaction(it.toEntity()) }
            backupData.dues.forEach { dueDao.insertDue(it.toEntity()) }
            backupData.timelineEntries.forEach { timelineDao.insertTimelineEntry(it.toEntity()) }
        }
    }

    override suspend fun clearAllData() {
        database.clearAllTables()
    }
}
