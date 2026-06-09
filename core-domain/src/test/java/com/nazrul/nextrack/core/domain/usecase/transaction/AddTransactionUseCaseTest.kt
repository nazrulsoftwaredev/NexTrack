package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.common.result.NexResult
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import javax.inject.Provider

class AddTransactionUseCaseTest {

    private lateinit var useCase: AddTransactionUseCase
    private val transactionRepository: TransactionRepository = mockk()
    private val walletRepository: WalletRepository = mockk()
    private val networkRepository: com.nazrul.nextrack.core.domain.repository.NetworkRepository = mockk()
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase = mockk()
    private val automationService: AutomationService = mockk()
    private val automationServiceProvider: Provider<AutomationService> = mockk()

    @Before
    fun setUp() {
        coEvery { automationServiceProvider.get() } returns automationService
        coEvery { automationService.onTransactionCreated(any(), any(), any()) } returns Unit
        coEvery { networkRepository.getAllEntities() } returns kotlinx.coroutines.flow.flowOf(emptyList())
        useCase = AddTransactionUseCase(
            transactionRepository,
            walletRepository,
            networkRepository,
            addTimelineEntryUseCase,
            automationServiceProvider
        )
    }

    @Test
    fun `invoke should use atomic repository method and return success`() = runTest {
        // Given
        val walletId = 1L
        val wallet = Wallet(id = walletId, name = "Cash", type = "Cash", balance = 1000.0)
        val transaction = Transaction(
            id = 0,
            walletId = walletId,
            amount = 500.0,
            type = "Income",
            category = "Freelance",
            date = 123456789L
        )

        coEvery { transactionRepository.insertTransactionWithBalanceUpdate(any()) } returns Unit
        coEvery { walletRepository.getWalletById(walletId) } returns wallet
        coEvery { addTimelineEntryUseCase(any(), any(), any(), any()) } returns Unit

        // When
        val result = useCase(transaction)

        // Then
        assertTrue(result is NexResult.Success)
        coVerify { transactionRepository.insertTransactionWithBalanceUpdate(transaction) }
        coVerify { 
            addTimelineEntryUseCase(
                title = "Income: Freelance",
                content = "৳500.0",
                type = "TRANSACTION"
            ) 
        }
        coVerify { automationService.onTransactionCreated(500.0, "Income", walletId) }
    }
}
