package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetRecentCategories @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(): Flow<List<String>> {
        return repository.getAllTransactions().map { transactions ->
            transactions.map { it.category }
                .distinct()
                .take(10)
        }
    }
}
