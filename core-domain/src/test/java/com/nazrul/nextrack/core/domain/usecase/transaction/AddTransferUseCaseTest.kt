package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.common.result.NexException
import com.nazrul.nextrack.core.common.result.NexResult
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AddTransferUseCaseTest {

    private lateinit var useCase: AddTransferUseCase
    private val transactionRepository: TransactionRepository = mockk()
    private val walletRepository: WalletRepository = mockk()
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase = mockk()

    @Before
    fun setUp() {
        useCase = AddTransferUseCase(
            transactionRepository,
            walletRepository,
            addTimelineEntryUseCase
        )
    }

    @Test
    fun `invoke should use atomic transfer and return success when funds are sufficient`() = runTest {
        // Given
        val fromId = 1L
        val toId = 2L
        val amount = 500.0
        val fee = 10.0
        val fromWallet = Wallet(id = fromId, name = "Bank", type = "Bank", balance = 1000.0)
        val toWallet = Wallet(id = toId, name = "Cash", type = "Cash", balance = 100.0)

        coEvery { walletRepository.getWalletById(fromId) } returns fromWallet
        coEvery { walletRepository.getWalletById(toId) } returns toWallet
        coEvery { transactionRepository.executeTransfer(any(), any(), any(), any(), any(), any()) } returns 123L
        coEvery { addTimelineEntryUseCase(any(), any(), any(), any()) } returns Unit

        // When
        val result = useCase(fromId, toId, amount, fee, "Test transfer")

        // Then
        assertTrue(result is NexResult.Success)
        coVerify { 
            transactionRepository.executeTransfer(
                fromWalletId = fromId,
                toWalletId = toId,
                amount = amount,
                fee = fee,
                note = "Test transfer",
                date = any()
            ) 
        }
        coVerify { 
            addTimelineEntryUseCase(
                title = "Wallet Transfer",
                content = "Transferred ৳500.0 from Bank to Cash (Fee: ৳10.0)",
                type = "TRANSFER",
                linkedId = 123L
            ) 
        }
    }

    @Test
    fun `invoke should return Error with InsufficientFundsException when funds are low`() = runTest {
        // Given
        val fromId = 1L
        val toId = 2L
        val amount = 500.0
        val fee = 10.0
        val fromWallet = Wallet(id = fromId, name = "Bank", type = "Bank", balance = 400.0)
        val toWallet = Wallet(id = toId, name = "Cash", type = "Cash", balance = 100.0)

        coEvery { walletRepository.getWalletById(fromId) } returns fromWallet
        coEvery { walletRepository.getWalletById(toId) } returns toWallet

        // When
        val result = useCase(fromId, toId, amount, fee, "Test transfer")

        // Then
        assertTrue(result is NexResult.Error)
        assertTrue((result as NexResult.Error).exception is NexException.InsufficientFundsException)
    }
}
