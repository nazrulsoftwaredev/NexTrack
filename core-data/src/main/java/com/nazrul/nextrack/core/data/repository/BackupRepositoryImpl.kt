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

            backupData.networkEntities.map { it.toEntity() }.let { networkDao.insertEntities(it) }
            backupData.wallets.map { it.toEntity() }.let { walletDao.insertWallets(it) }
            backupData.workLogs.map { it.toEntity() }.let { workLogDao.insertWorkLogs(it) }
            backupData.transactions.map { it.toEntity() }.let { transactionDao.insertTransactions(it) }
            backupData.dues.map { it.toEntity() }.let { dueDao.insertDues(it) }
            backupData.timelineEntries.map { it.toEntity() }.let { timelineDao.insertTimelineEntries(it) }
        }
    }

    override suspend fun clearAllData() {
        database.clearAllTables()
    }
}
