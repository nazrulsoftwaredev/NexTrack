package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetTransactionsUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(): Flow<List<Transaction>> {
        return repository.getAllTransactions()
    }
}
