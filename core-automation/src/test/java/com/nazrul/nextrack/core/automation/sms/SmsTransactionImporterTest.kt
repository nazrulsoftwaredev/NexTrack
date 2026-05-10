package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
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
    private val addTransactionUseCase: AddTransactionUseCase = mockk()
    private val walletRepository: WalletRepository = mockk()
    private val stateStore: SmsImportStateStore = mockk()

    private lateinit var importer: SmsTransactionImporter

    @Before
    fun setUp() {
        importer = SmsTransactionImporter(
            inboxReader = inboxReader,
            parser = parser,
            addTransactionUseCase = addTransactionUseCase,
            walletRepository = walletRepository,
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
            isDefault = false
        )
        val defaultWallet = Wallet(
            id = 1,
            name = "Cash",
            type = "Physical",
            accountNumber = null,
            balance = 500.0,
            isDefault = true
        )

        every { walletRepository.getAllWallets() } returns flowOf(listOf(defaultWallet, matchingWallet))
        every { stateStore.getLastState() } returns SmsImportStateStore.ImportState(0L, 0L)
        every { inboxReader.readInboxSince(any(), any()) } returns listOf(
            SmsMessage(
                id = 10,
                address = "BRAC-BANK",
                body = "Tk 4,350.00 has been transferred from your BBL A/C: 1**0001 to BKASH wallet: 01759681631. Available balance is Tk 279,497.51. Queries: call 16221.",
                date = 1734552000000L
            )
        )
        coEvery { addTransactionUseCase(any()) } returns Unit
        every { stateStore.updateLastState(any()) } returns Unit

        val result = importer.importNewMessages()

        assertEquals(1, result.importedCount)
        coVerify {
            addTransactionUseCase(
                match {
                    it.walletId == matchingWallet.id &&
                        it.amount == 4350.0 &&
                        it.type == "Expense" &&
                        it.transactionId == null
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

        val defaultWallet = Wallet(
            id = 7,
            name = "Cash",
            type = "Physical",
            accountNumber = null,
            balance = 500.0,
            isDefault = true
        )

        every { walletRepository.getAllWallets() } returns flowOf(listOf(defaultWallet))
        every { stateStore.getLastState() } returns SmsImportStateStore.ImportState(0L, 0L)
        every { inboxReader.readInboxSince(any(), any()) } returns listOf(
            SmsMessage(
                id = 20,
                address = "16216",
                body = "Tk1.00 paid through e-Commerce gateway. NetBal: Tk19.00 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody",
                date = 1744176852000L
            )
        )
        coEvery { addTransactionUseCase(any()) } returns Unit
        every { stateStore.updateLastState(any()) } returns Unit

        val result = importer.importNewMessages()

        assertEquals(1, result.importedCount)
        coVerify {
            addTransactionUseCase(
                match {
                    it.walletId == defaultWallet.id &&
                        it.amount == 1.0 &&
                        it.type == "Expense" &&
                        it.transactionId == "6377071962"
                }
            )
        }
    }
}




