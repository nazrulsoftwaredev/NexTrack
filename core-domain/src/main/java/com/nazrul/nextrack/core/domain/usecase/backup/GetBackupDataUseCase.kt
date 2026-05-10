package com.nazrul.nextrack.core.domain.usecase.backup

import com.nazrul.nextrack.core.domain.model.BackupData
import com.nazrul.nextrack.core.domain.repository.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class GetBackupDataUseCase @Inject constructor(
    private val networkRepository: NetworkRepository,
    private val workLogRepository: WorkLogRepository,
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    private val dueRepository: DueRepository,
    private val timelineRepository: TimelineRepository
) {
    suspend operator fun invoke(): BackupData {
        return BackupData(
            networkEntities = networkRepository.getAllEntities().first(),
            workLogs = workLogRepository.getAllWorkLogs().first(),
            wallets = walletRepository.getAllWallets().first(),
            transactions = transactionRepository.getAllTransactions().first(),
            dues = dueRepository.getAllDues().first(),
            timelineEntries = timelineRepository.getAllTimelineEntries().first()
        )
    }
}
