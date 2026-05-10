package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class AddTransactionUseCaseTest {

    private lateinit var useCase: AddTransactionUseCase
    private val transactionRepository: TransactionRepository = mockk()
    private val walletRepository: WalletRepository = mockk()
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase = mockk()

    @Before
    fun setUp() {
        useCase = AddTransactionUseCase(transactionRepository, walletRepository, addTimelineEntryUseCase)
    }

    @Test
    fun `invoke should insert transaction, update wallet and add timeline entry for income`() = runTest {
        // Given
        val walletId = 1L
        val initialBalance = 1000.0
        val incomeAmount = 500.0
        val wallet = Wallet(id = walletId, name = "Cash", type = "Cash", balance = initialBalance)
        val transaction = Transaction(
            id = 0,
            walletId = walletId,
            amount = incomeAmount,
            type = "Income",
            category = "Freelance",
            date = 123456789L
        )

        coEvery { transactionRepository.insertTransaction(any()) } returns Unit
        coEvery { walletRepository.getWalletById(walletId) } returns wallet
        coEvery { walletRepository.updateWallet(any()) } returns Unit
        coEvery { addTimelineEntryUseCase(any(), any(), any(), any()) } returns Unit

        // When
        useCase(transaction)

        // Then
        coVerify { transactionRepository.insertTransaction(transaction) }
        coVerify { walletRepository.updateWallet(wallet.copy(balance = initialBalance + incomeAmount)) }
        coVerify { 
            addTimelineEntryUseCase(
                title = "Income: Freelance",
                content = "Amount: ৳500.0",
                type = "TRANSACTION"
            ) 
        }
    }

    @Test
    fun `invoke should insert transaction, update wallet and add timeline entry for expense`() = runTest {
        // Given
        val walletId = 1L
        val initialBalance = 1000.0
        val expenseAmount = 200.0
        val wallet = Wallet(id = walletId, name = "Cash", type = "Cash", balance = initialBalance)
        val transaction = Transaction(
            id = 0,
            walletId = walletId,
            amount = expenseAmount,
            type = "Expense",
            category = "Food",
            date = 123456789L
        )

        coEvery { transactionRepository.insertTransaction(any()) } returns Unit
        coEvery { walletRepository.getWalletById(walletId) } returns wallet
        coEvery { walletRepository.updateWallet(any()) } returns Unit
        coEvery { addTimelineEntryUseCase(any(), any(), any(), any()) } returns Unit

        // When
        useCase(transaction)

        // Then
        coVerify { transactionRepository.insertTransaction(transaction) }
        coVerify { walletRepository.updateWallet(wallet.copy(balance = initialBalance - expenseAmount)) }
        coVerify { 
            addTimelineEntryUseCase(
                title = "Expense: Food",
                content = "Amount: ৳200.0",
                type = "TRANSACTION"
            ) 
        }
    }
}
