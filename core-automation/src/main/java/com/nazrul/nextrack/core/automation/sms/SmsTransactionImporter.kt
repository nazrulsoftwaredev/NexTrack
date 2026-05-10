package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Transaction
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
    private val stateStore: SmsImportStateStore
) {
    suspend fun importNewMessages(): ImportResult {
        if (!parser.hasAllowedSenders()) {
            return ImportResult(0, skipped = true)
        }

        val state = stateStore.getLastState()
        val messages = inboxReader.readInboxSince(state.lastDate, state.lastId)
        if (messages.isEmpty()) {
            return ImportResult(0)
        }

        val wallets = walletRepository.getAllWallets().first()
        val defaultWalletId = wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id
            ?: return ImportResult(0)
        var importedCount = 0

        for (message in messages) {
            val parsed = parser.parse(message) ?: continue
            val walletId = resolveWalletId(wallets, parsed.accountNumbers)
                ?: if (parsed.accountNumbers.isEmpty()) defaultWalletId else null
            if (walletId == null) {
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
            importedCount += 1
        }

        val lastMessage = messages.last()
        stateStore.updateLastState(
            SmsImportStateStore.ImportState(
                lastDate = lastMessage.date,
                lastId = lastMessage.id
            )
        )

        return ImportResult(importedCount)
    }

    private fun resolveWalletId(wallets: List<com.nazrul.nextrack.core.domain.model.Wallet>, accountNumbers: Set<String>): Long? {
        if (accountNumbers.isEmpty()) {
            return null
        }

        val matchedWallet = SmsAccountMatcher.selectBestWallet(wallets, accountNumbers)
        if (matchedWallet == null) {
            Timber.w("No wallet matched SMS account numbers: %s", accountNumbers.joinToString())
            return null
        }

        return matchedWallet.id
    }

    data class ImportResult(
        val importedCount: Int,
        val skipped: Boolean = false
    )
}




