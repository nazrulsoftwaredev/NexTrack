package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.common.result.NexException
import com.nazrul.nextrack.core.common.result.NexResult
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject
import javax.inject.Provider

class AddTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase,
    private val automationService: Provider<AutomationService>
) {
    suspend operator fun invoke(transaction: Transaction): NexResult<Unit> = try {
        // Atomic insert and balance update
        transactionRepository.insertTransactionWithBalanceUpdate(transaction)

        // Get updated wallet for timeline (it should exist if insertTransactionWithBalanceUpdate succeeded)
        val wallet = walletRepository.getWalletById(transaction.walletId)
        if (wallet != null) {
            // Auto-add to timeline
            addTimelineEntryUseCase(
                title = "${transaction.type}: ${transaction.category}",
                content = buildString {
                    append("৳${transaction.amount}")
                    if (transaction.note.isNotBlank()) append(" - ${transaction.note}")
                    transaction.transactionId?.takeIf { it.isNotBlank() }?.let { append(" [TxnID: $it]") }
                },
                type = "TRANSACTION"
            )
        }

        // Trigger automation (auto-goal contribution, low balance check)
        automationService.get().onTransactionCreated(transaction.amount, transaction.type, transaction.walletId)
        
        NexResult.Success(Unit)
    } catch (e: android.database.sqlite.SQLiteFullException) {
        NexResult.Error(NexException.DatabaseException("Device storage is full. Please free up space and try again.", e))
    } catch (e: Exception) {
        NexResult.Error(NexException.DatabaseException("Failed to add transaction", e))
    }
}
