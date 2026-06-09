package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fix 13: Parser metrics tracking.
 */
data class ParserMetrics(
    val totalMessages: Int = 0,
    val parsedMessages: Int = 0,
    val spamMessages: Int = 0,
    val duplicateMessages: Int = 0
) {
    val parseRate: Float get() = if (totalMessages > 0) parsedMessages.toFloat() / totalMessages else 0f
    val spamRate: Float get() = if (totalMessages > 0) spamMessages.toFloat() / totalMessages else 0f
    val duplicateRate: Float get() = if (totalMessages > 0) duplicateMessages.toFloat() / totalMessages else 0f
}

@Singleton
class SmsTransactionImporter @Inject constructor(
    private val inboxReader: SmsInboxReader,
    private val parser: BankSmsParser,
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    private val stateStore: SmsImportStateStore
) {
    /** Fix 13: Last import metrics */
    var lastMetrics: ParserMetrics = ParserMetrics()
        private set

    suspend fun importNewMessages(): ImportResult {
        if (!parser.hasAllowedSenders()) return ImportResult(0, skipped = true)

        val wallets = walletRepository.getAllWallets().first()
        if (wallets.isEmpty()) return ImportResult(0)

        // Build wallet createdAt lookup for filtering out pre-existing SMS
        val walletCreatedAt = wallets.associate { it.id to it.createdAt }

        // Fix 6: Build indexed wallet map for O(1) lookup by last 4 digits
        val walletIndex = buildWalletIndex(wallets)

        // Fix 5: Batch fingerprint dedup — load recent txn IDs once into HashSet
        val knownTxnIds = transactionRepository.getRecentTransactionIds(1000).toHashSet()
        val seenFingerprints = HashSet<String>(256)

        var totalImported = 0
        // Fix 8: Cap preview list size
        val allImported = mutableListOf<ImportedTransaction>()
        var metrics = ParserMetrics()

        var hasMore = true
        while (hasMore) {
            val state = stateStore.getLastState()
            val messages = inboxReader.readInboxSince(state.lastDate, state.lastId, limit = 100)
            if (messages.isEmpty()) break
            hasMore = messages.size == 100

            // Fix 15: Chunk parallelism for parsing
            val parsedResults = coroutineScope {
                messages.chunked(50).map { chunk ->
                    async(Dispatchers.Default) {
                        chunk.map { msg -> msg to parser.parse(msg) }
                    }
                }.awaitAll().flatten()
            }

            metrics = metrics.copy(totalMessages = metrics.totalMessages + messages.size)

            val batch = mutableListOf<Transaction>()

            for ((message, parsed) in parsedResults) {
                if (parsed == null) {
                    metrics = metrics.copy(spamMessages = metrics.spamMessages + 1)
                    continue
                }

                metrics = metrics.copy(parsedMessages = metrics.parsedMessages + 1)

                val walletId = resolveWalletId(wallets, walletIndex, parsed)
                    ?: continue // Skip SMS that doesn't match any user-created wallet

                // Skip SMS that predates the wallet's creation — only import forward
                val createdAt = walletCreatedAt[walletId] ?: continue
                if (parsed.date < createdAt) continue

                // Fix 5: Fast in-memory dedup by txnId
                val txnId = parsed.transactionId
                if (!txnId.isNullOrBlank() && txnId in knownTxnIds) {
                    metrics = metrics.copy(duplicateMessages = metrics.duplicateMessages + 1)
                    continue
                }

                // Fix 5: Fingerprint dedup via HashSet (no DB query per transaction)
                val fp = parsed.fingerprint
                if (fp in seenFingerprints) {
                    metrics = metrics.copy(duplicateMessages = metrics.duplicateMessages + 1)
                    continue
                }

                // Only fall back to DB for messages without txnId
                if (txnId.isNullOrBlank()) {
                    val windowMs = 2 * 60 * 1000L
                    if (transactionRepository.existsByFingerprint(walletId, parsed.amount, parsed.date - windowMs, parsed.date + windowMs, parsed.typeString)) {
                        metrics = metrics.copy(duplicateMessages = metrics.duplicateMessages + 1)
                        seenFingerprints.add(fp)
                        continue
                    }
                }

                val wallet = wallets.find { it.id == walletId }
                val walletNameLower = wallet?.name?.lowercase().orEmpty()
                val walletTypeLower = wallet?.type?.lowercase().orEmpty()
                val isMobileWallet = walletTypeLower in SmsAccountMatcher.BKASH_WALLET_TYPES ||
                        listOf("bkash", "nagad", "rocket", "upay").any { walletNameLower.contains(it) }

                val isUnconfirmed = isMobileWallet && (
                        parsed.category == SmsTransactionCategory.CASH_IN ||
                        parsed.category == SmsTransactionCategory.RECEIVE_MONEY ||
                        parsed.category == SmsTransactionCategory.ADD_MONEY
                )

                val note = if (isUnconfirmed) {
                    "[UNCONFIRMED_SMS] ${parsed.note}".trim()
                } else {
                    parsed.note
                }

                batch.add(Transaction(
                    walletId = walletId,
                    amount = parsed.amount,
                    fee = parsed.fee,
                    balanceAfter = parsed.balanceAfter,
                    type = parsed.typeString,
                    category = parsed.categoryString,
                    note = note,
                    date = parsed.date,
                    transactionId = txnId
                ))
                txnId?.let { knownTxnIds.add(it) }
                seenFingerprints.add(fp)

                // Fix 8: Cap preview items to prevent OOM
                if (allImported.size < 100) {
                    allImported.add(ImportedTransaction(
                        amount = parsed.amount,
                        type = parsed.typeString,
                        walletName = wallets.find { it.id == walletId }?.name ?: "Unknown",
                        walletId = walletId
                    ))
                }
            }

            if (batch.isNotEmpty()) {
                for (txn in batch) {
                    transactionRepository.insertTransactionWithBalanceUpdate(txn)
                }
            }

            val lastMessage = messages.last()
            stateStore.updateLastState(SmsImportStateStore.ImportState(lastDate = lastMessage.date, lastId = lastMessage.id))
            totalImported += batch.size
        }

        lastMetrics = metrics
        Timber.d("SMS import complete: $totalImported imported. Metrics: parsed=${metrics.parsedMessages}, spam=${metrics.spamMessages}, dupes=${metrics.duplicateMessages}")
        return ImportResult(totalImported, transactions = allImported, metrics = metrics)
    }

    /** Fix 6: Build indexed wallet map keyed by last 4 digits of account number */
    private fun buildWalletIndex(wallets: List<Wallet>): Map<String, Wallet> {
        val index = HashMap<String, Wallet>()
        for (wallet in wallets) {
            val acct = wallet.accountNumber?.filter { it.isDigit() } ?: continue
            if (acct.length >= 4) {
                index[acct.takeLast(4)] = wallet
            }
        }
        return index
    }

    /** Fix 6: O(1) wallet lookup with fallback to full matcher. Returns null if no match. */
    private fun resolveWalletId(
        wallets: List<Wallet>,
        walletIndex: Map<String, Wallet>,
        parsed: ParsedBankTransaction
    ): Long? {
        // Try fast index lookup first
        for (acct in parsed.accountNumbers) {
            val digits = acct.filter { it.isDigit() }
            if (digits.length >= 4) {
                walletIndex[digits.takeLast(4)]?.let { return it.id }
            }
        }
        // Fallback to full matcher — returns null if SMS doesn't match any user-added wallet
        return SmsAccountMatcher.resolveWallet(wallets, parsed, parser)?.id
    }

    data class ImportResult(
        val importedCount: Int,
        val skipped: Boolean = false,
        val transactions: List<ImportedTransaction> = emptyList(),
        val metrics: ParserMetrics = ParserMetrics()
    )

    data class ImportedTransaction(
        val amount: Double,
        val type: String,
        val walletName: String,
        val walletId: Long
    )
}
