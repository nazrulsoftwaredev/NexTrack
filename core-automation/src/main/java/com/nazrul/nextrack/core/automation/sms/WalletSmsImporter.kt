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
        var lastDate = 0L
        var lastId = 0L

        while (true) {
            val messages = inboxReader.readInboxSince(lastDate, lastId, limit = 200)
            if (messages.isEmpty()) break

            val toImport = mutableListOf<Transaction>()

            for (message in messages) {
                val parsed = parser.parse(message) ?: continue
                if (!matchesWallet(wallet, parsed)) continue
                if (isDuplicate(parsed, wallet.id)) continue

                toImport.add(Transaction(
                    walletId = wallet.id,
                    amount = parsed.amount,
                    fee = parsed.fee,
                    balanceAfter = parsed.balanceAfter,
                    type = parsed.type,
                    category = parsed.category,
                    note = parsed.note,
                    date = parsed.date,
                    transactionId = parsed.transactionId
                ))
            }

            if (toImport.isNotEmpty()) {
                transactionRepository.insertTransactions(toImport)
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
        // bKash wallet: match by sender
        val walletType = wallet.type.lowercase()
        if (walletType in SmsAccountMatcher.BKASH_WALLET_TYPES) {
            return parser.isBkashSender(parsed.sender)
        }
        // Bank wallet: match by account number last digits
        val accountNumber = wallet.accountNumber
        if (accountNumber.isNullOrBlank() || parsed.accountNumbers.isEmpty()) return false
        return SmsAccountMatcher.matches(accountNumber, parsed.accountNumbers)
    }

    private suspend fun isDuplicate(parsed: ParsedBankTransaction, walletId: Long): Boolean {
        if (!parsed.transactionId.isNullOrBlank()) {
            return transactionRepository.existsByTransactionId(parsed.transactionId)
        }
        val windowMs = 2 * 60 * 1000L
        return transactionRepository.existsByFingerprint(walletId, parsed.amount, parsed.date - windowMs, parsed.date + windowMs, parsed.type)
    }
}
