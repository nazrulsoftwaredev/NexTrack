package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Scans all SMS in inbox and imports transactions matching a specific wallet.
 * Called when a new wallet is created to backfill historical transactions.
 */
@Singleton
class WalletSmsImporter @Inject constructor(
    private val inboxReader: SmsInboxReader,
    private val parser: BankSmsParser,
    private val transactionRepository: TransactionRepository
) {
    suspend fun importForWallet(wallet: Wallet): Int {
        var totalImported = 0
        var lastDate = wallet.createdAt  // Only import SMS after wallet was created
        var lastId = 0L

        // Fix 5: Batch dedup — load known txn IDs once
        val knownTxnIds = transactionRepository.getRecentTransactionIds(1000).toHashSet()
        val seenFingerprints = HashSet<String>(256)

        while (true) {
            val messages = inboxReader.readInboxSince(lastDate, lastId, limit = 200)
            if (messages.isEmpty()) break

            val toImport = mutableListOf<Transaction>()

            for (message in messages) {
                val parsed = parser.parse(message) ?: continue
                if (!matchesWallet(wallet, parsed)) continue

                // Fix 5: In-memory dedup
                val txnId = parsed.transactionId
                if (!txnId.isNullOrBlank() && txnId in knownTxnIds) continue

                val fp = parsed.fingerprint
                if (fp in seenFingerprints) continue

                // Fallback DB check only for messages without txnId
                if (txnId.isNullOrBlank()) {
                    val windowMs = 2 * 60 * 1000L
                    if (transactionRepository.existsByFingerprint(wallet.id, parsed.amount, parsed.date - windowMs, parsed.date + windowMs, parsed.typeString)) {
                        seenFingerprints.add(fp)
                        continue
                    }
                }

                toImport.add(Transaction(
                    walletId = wallet.id,
                    amount = parsed.amount,
                    fee = parsed.fee,
                    balanceAfter = parsed.balanceAfter,
                    type = parsed.typeString,
                    category = parsed.categoryString,
                    note = parsed.note,
                    date = parsed.date,
                    transactionId = txnId
                ))
                txnId?.let { knownTxnIds.add(it) }
                seenFingerprints.add(fp)
            }

            if (toImport.isNotEmpty()) {
                for (txn in toImport) {
                    transactionRepository.insertTransactionWithBalanceUpdate(txn)
                }
                totalImported += toImport.size
            }

            val last = messages.last()
            lastDate = last.date
            lastId = last.id

            if (messages.size < 200) break
        }

        Timber.d("WalletSmsImporter: imported $totalImported transactions for wallet '${wallet.name}'")
        return totalImported
    }

    private fun matchesWallet(wallet: Wallet, parsed: ParsedBankTransaction): Boolean {
        val walletType = wallet.type.lowercase()
        if (walletType in SmsAccountMatcher.BKASH_WALLET_TYPES) {
            return parser.isBkashSender(parsed.sender)
        }
        if (walletType in SmsAccountMatcher.NAGAD_WALLET_TYPES) {
            val normalized = parsed.sender.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
            return normalized.contains("NAGAD") || normalized.contains("16167")
        }
        val accountNumber = wallet.accountNumber
        if (accountNumber.isNullOrBlank() || parsed.accountNumbers.isEmpty()) return false
        return SmsAccountMatcher.matches(accountNumber, parsed.accountNumbers)
    }
}
