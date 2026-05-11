package com.nazrul.nextrack.core.domain.usecase.transaction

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
    suspend operator fun invoke(transaction: Transaction) {
        transactionRepository.insertTransaction(transaction)

        // Auto-update wallet balance
        val wallet = walletRepository.getWalletById(transaction.walletId)
        if (wallet != null) {
            val newBalance = when (transaction.type) {
                "Income" -> wallet.balance + transaction.amount - transaction.fee
                "Expense" -> wallet.balance - transaction.amount - transaction.fee
                else -> wallet.balance
            }
            walletRepository.updateWallet(wallet.copy(balance = newBalance))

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
        automationService.get().onTransactionCreated(transaction.amount, transaction.type)
    }
}
