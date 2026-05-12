package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsTransactionImporter @Inject constructor(
    private val inboxReader: SmsInboxReader,
    private val parser: BankSmsParser,
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    private val stateStore: SmsImportStateStore
) {
    suspend fun importNewMessages(): ImportResult {
        if (!parser.hasAllowedSenders()) {
            return ImportResult(0, skipped = true)
        }

        val wallets = walletRepository.getAllWallets().first()
        val defaultWalletId = wallets.firstOrNull { it.isDefault }?.id
            ?: wallets.firstOrNull()?.id
            ?: return ImportResult(0)

        var totalImported = 0
        val allImportedSummary = mutableListOf<ImportedTransaction>()

        // Process in batches of 100 to avoid OOM
        var hasMore = true
        while (hasMore) {
            val state = stateStore.getLastState()
            val messages = inboxReader.readInboxSince(state.lastDate, state.lastId, limit = 100)
            if (messages.isEmpty()) break
            hasMore = messages.size == 100

            val transactionsToImport = mutableListOf<Transaction>()

            for (message in messages) {
                val parsed = parser.parse(message) ?: continue
                val walletId = SmsAccountMatcher.resolveWallet(wallets, parsed, parser)?.id
                    ?: defaultWalletId
                if (walletId == null) continue

                if (isDuplicate(parsed, walletId)) {
                    Timber.d("SMS skipped (duplicate): txnId=${parsed.transactionId}, amount=${parsed.amount}")
                    continue
                }

                val transaction = Transaction(
                    walletId = walletId,
                    amount = parsed.amount,
                    fee = parsed.fee,
                    balanceAfter = parsed.balanceAfter,
                    type = parsed.type,
                    category = parsed.category,
                    note = parsed.note,
                    date = parsed.date,
                    transactionId = parsed.transactionId
                )
                transactionsToImport.add(transaction)
                allImportedSummary.add(
                    ImportedTransaction(parsed.amount, parsed.type, wallets.find { it.id == walletId }?.name ?: "Unknown")
                )
            }

            if (transactionsToImport.isNotEmpty()) {
                transactionRepository.insertTransactions(transactionsToImport)
            }

            val lastMessage = messages.last()
            stateStore.updateLastState(
                SmsImportStateStore.ImportState(lastDate = lastMessage.date, lastId = lastMessage.id)
            )
            totalImported += transactionsToImport.size
        }

        return ImportResult(totalImported, transactions = allImportedSummary)
    }

    private suspend fun isDuplicate(parsed: ParsedBankTransaction, walletId: Long): Boolean {
        val txnId = parsed.transactionId
        if (!txnId.isNullOrBlank()) {
            return transactionRepository.existsByTransactionId(txnId)
        }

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
