package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsTransactionImporter @Inject constructor(
    private val inboxReader: SmsInboxReader,
    private val parser: BankSmsParser,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    private val stateStore: SmsImportStateStore
) {
    suspend fun importNewMessages(): ImportResult {
        if (!parser.hasAllowedSenders()) {
            return ImportResult(0, skipped = true)
        }

        val state = stateStore.getLastState()
        val messages = inboxReader.readInboxSince(state.lastDate, state.lastId)
        if (messages.isEmpty()) return ImportResult(0)

        val wallets = walletRepository.getAllWallets().first()
        val defaultWalletId = wallets.firstOrNull { it.isDefault }?.id
            ?: wallets.firstOrNull()?.id
            ?: return ImportResult(0)

        var importedCount = 0
        val importedTransactions = mutableListOf<ImportedTransaction>()

        for (message in messages) {
            val parsed = parser.parse(message) ?: continue
            val walletId = resolveWalletId(wallets, parsed.accountNumbers)
                ?: if (parsed.accountNumbers.isEmpty()) defaultWalletId else null
            if (walletId == null) continue

            // ─── Deduplication ──────────────────────────────────────────
            if (isDuplicate(parsed, walletId)) {
                Timber.d("SMS skipped (duplicate): txnId=${parsed.transactionId}, amount=${parsed.amount}")
                continue
            }

            addTransactionUseCase(
                Transaction(
                    walletId = walletId,
                    amount = parsed.amount,
                    type = parsed.type,
                    category = parsed.category,
                    note = parsed.note,
                    date = parsed.date,
                    transactionId = parsed.transactionId
                )
            )
            importedCount++
            importedTransactions.add(
                ImportedTransaction(parsed.amount, parsed.type, wallets.find { it.id == walletId }?.name ?: "Unknown")
            )
        }

        val lastMessage = messages.last()
        stateStore.updateLastState(
            SmsImportStateStore.ImportState(lastDate = lastMessage.date, lastId = lastMessage.id)
        )

        return ImportResult(importedCount, transactions = importedTransactions)
    }

    /**
     * Deduplication logic:
     * 1. If SMS has a transactionId, check exact match
     * 2. Otherwise, check fingerprint: same wallet + amount + type within 2-minute window
     */
    private suspend fun isDuplicate(parsed: ParsedBankTransaction, walletId: Long): Boolean {
        // Check by transaction ID first (most reliable)
        val txnId = parsed.transactionId
        if (!txnId.isNullOrBlank()) {
            return transactionRepository.existsByTransactionId(txnId)
        }

        // Fingerprint check: same wallet, amount, type within ±2 minutes
        val windowMs = 2 * 60 * 1000L
        return transactionRepository.existsByFingerprint(
            walletId = walletId,
            amount = parsed.amount,
            dateStart = parsed.date - windowMs,
            dateEnd = parsed.date + windowMs,
            type = parsed.type
        )
    }

    private fun resolveWalletId(wallets: List<com.nazrul.nextrack.core.domain.model.Wallet>, accountNumbers: Set<String>): Long? {
        if (accountNumbers.isEmpty()) return null
        return SmsAccountMatcher.selectBestWallet(wallets, accountNumbers)?.id
    }

    data class ImportResult(
        val importedCount: Int,
        val skipped: Boolean = false,
        val transactions: List<ImportedTransaction> = emptyList()
    )

    data class ImportedTransaction(
        val amount: Double,
        val type: String,
        val walletName: String
    )
}
