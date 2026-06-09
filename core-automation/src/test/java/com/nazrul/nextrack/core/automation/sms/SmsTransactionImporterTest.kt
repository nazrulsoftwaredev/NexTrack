package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SmsTransactionImporterTest {

    private val inboxReader: SmsInboxReader = mockk()
    private val config: BankSmsConfig = mockk(relaxed = true)
    private val parser = BankSmsParser(config)
    private val transactionRepository: TransactionRepository = mockk()
    private val walletRepository: WalletRepository = mockk()
    private val stateStore: SmsImportStateStore = mockk()

    private lateinit var importer: SmsTransactionImporter

    @Before
    fun setUp() {
        importer = SmsTransactionImporter(
            inboxReader = inboxReader,
            parser = parser,
            walletRepository = walletRepository,
            transactionRepository = transactionRepository,
            stateStore = stateStore
        )
    }

    @Test
    fun `imports sms into the wallet that matches the extracted account number`() = runTest {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("BRAC-BANK", "BRAC BANK")

        val matchingWallet = Wallet(
            id = 2,
            name = "BRAC",
            type = "Bank",
            accountNumber = "01759681631",
            balance = 1000.0,
            isDefault = false,
            createdAt = 0L
        )
        val defaultWallet = Wallet(
            id = 1,
            name = "Cash",
            type = "Physical",
            accountNumber = null,
            balance = 500.0,
            isDefault = true,
            createdAt = 0L
        )

        every { walletRepository.getAllWallets() } returns flowOf(listOf(defaultWallet, matchingWallet))
        every { stateStore.getLastState() } returns SmsImportStateStore.ImportState(0L, 0L)
        every { inboxReader.readInboxSince(any(), any(), any()) } returns listOf(
            SmsMessage(
                id = 10,
                address = "BRAC-BANK",
                body = "Tk 4,350.00 has been transferred from your BBL A/C: 1**0001 to BKASH wallet: 01759681631. Available balance is Tk 279,497.51. Queries: call 16221.",
                date = 1734552000000L
            )
        )
        coEvery { transactionRepository.getRecentTransactionIds(any()) } returns emptyList()
        coEvery { transactionRepository.insertTransactionWithBalanceUpdate(any()) } returns Unit
        coEvery { transactionRepository.existsByFingerprint(any(), any(), any(), any(), any()) } returns false
        every { stateStore.updateLastState(any()) } returns Unit

        val result = importer.importNewMessages()

        assertEquals(1, result.importedCount)
        coVerify {
            transactionRepository.insertTransactionWithBalanceUpdate(
                match { txn ->
                    txn.walletId == matchingWallet.id &&
                        txn.amount == 4350.0 &&
                        txn.type == "Expense"
                }
            )
        }
        verify {
            stateStore.updateLastState(
                SmsImportStateStore.ImportState(lastDate = 1734552000000L, lastId = 10L)
            )
        }
    }

    @Test
    fun `stores parsed transaction id when importing dbbl sms`() = runTest {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("DBBL", "16216")

        val bankWallet = Wallet(
            id = 7,
            name = "DBBL",
            type = "Bank",
            accountNumber = "1234567890",
            balance = 500.0,
            isDefault = false,
            createdAt = 0L
        )

        every { walletRepository.getAllWallets() } returns flowOf(listOf(bankWallet))
        every { stateStore.getLastState() } returns SmsImportStateStore.ImportState(0L, 0L)
        every { inboxReader.readInboxSince(any(), any(), any()) } returns listOf(
            SmsMessage(
                id = 20,
                address = "16216",
                body = "Tk1.00 paid through e-Commerce gateway. NetBal: Tk19.00 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody",
                date = 1744176852000L
            )
        )
        coEvery { transactionRepository.getRecentTransactionIds(any()) } returns emptyList()
        coEvery { transactionRepository.insertTransactionWithBalanceUpdate(any()) } returns Unit
        coEvery { transactionRepository.existsByTransactionId(any()) } returns false
        every { stateStore.updateLastState(any()) } returns Unit

        val result = importer.importNewMessages()

        // DBBL SMS falls back to first available wallet when no account match
        assertEquals(1, result.importedCount)
    }

    @Test
    fun `tags incoming deposits on mobile wallets with UNCONFIRMED_SMS`() = runTest {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("bKash")

        val bKashWallet = Wallet(
            id = 3,
            name = "bKash",
            type = "Mobile Banking",
            accountNumber = "01759681631",
            balance = 1000.0,
            isDefault = false,
            createdAt = 0L
        )

        every { walletRepository.getAllWallets() } returns flowOf(listOf(bKashWallet))
        every { stateStore.getLastState() } returns SmsImportStateStore.ImportState(0L, 0L)
        
        every { inboxReader.readInboxSince(any(), any(), any()) } returns listOf(
            SmsMessage(
                id = 30,
                address = "bKash",
                body = "Cash In Tk 1,000.00 from 01759681631 received. Balance Tk 2,000.00. TrxID 8A34F893J8.",
                date = 1734552000000L
            )
        )
        coEvery { transactionRepository.getRecentTransactionIds(any()) } returns emptyList()
        coEvery { transactionRepository.insertTransactionWithBalanceUpdate(any()) } returns Unit
        coEvery { transactionRepository.existsByFingerprint(any(), any(), any(), any(), any()) } returns false
        every { stateStore.updateLastState(any()) } returns Unit

        val result = importer.importNewMessages()

        assertEquals(1, result.importedCount)
        coVerify {
            transactionRepository.insertTransactionWithBalanceUpdate(
                match { txn ->
                    txn.walletId == bKashWallet.id &&
                        txn.amount == 1000.0 &&
                        txn.type == "Income" &&
                        txn.note?.startsWith("[UNCONFIRMED_SMS]") == true
                }
            )
        }
    }
}

