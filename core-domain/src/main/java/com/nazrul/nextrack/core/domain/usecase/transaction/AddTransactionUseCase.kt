package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.common.result.NexException
import com.nazrul.nextrack.core.common.result.NexResult
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject
import javax.inject.Provider
import kotlinx.coroutines.flow.first

class AddTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val networkRepository: NetworkRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase,
    private val automationService: Provider<AutomationService>
) {
    suspend operator fun invoke(transaction: Transaction): NexResult<Unit> = try {
        // Resolve networkEntityId if it's null but category matches a contact name case-insensitively
        var resolvedTransaction = transaction
        if (transaction.networkEntityId == null && transaction.category.isNotBlank()) {
            val entities = networkRepository.getAllEntities().first()
            val matchingEntity = entities.find { it.name.equals(transaction.category, ignoreCase = true) }
            if (matchingEntity != null) {
                resolvedTransaction = transaction.copy(networkEntityId = matchingEntity.id)
            }
        }

        // Atomic insert and balance update
        transactionRepository.insertTransactionWithBalanceUpdate(resolvedTransaction)

        // Get updated wallet for timeline (it should exist if insertTransactionWithBalanceUpdate succeeded)
        val wallet = walletRepository.getWalletById(resolvedTransaction.walletId)
        if (wallet != null) {
            // Auto-add to timeline
            addTimelineEntryUseCase(
                title = "${resolvedTransaction.type}: ${resolvedTransaction.category}",
                content = buildString {
                    append("৳${resolvedTransaction.amount}")
                    if (resolvedTransaction.note.isNotBlank()) append(" - ${resolvedTransaction.note}")
                    resolvedTransaction.transactionId?.takeIf { it.isNotBlank() }?.let { append(" [TxnID: $it]") }
                },
                type = "TRANSACTION"
            )
        }

        // Trigger automation (auto-goal contribution, low balance check)
        automationService.get().onTransactionCreated(resolvedTransaction.amount, resolvedTransaction.type, resolvedTransaction.walletId)
        
        NexResult.Success(Unit)
    } catch (e: android.database.sqlite.SQLiteFullException) {
        NexResult.Error(NexException.DatabaseException("Device storage is full. Please free up space and try again.", e))
    } catch (e: Exception) {
        NexResult.Error(NexException.DatabaseException("Failed to add transaction", e))
    }
}
