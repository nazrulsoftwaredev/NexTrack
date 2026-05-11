package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.TransactionDao
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TransactionRepositoryImpl @Inject constructor(
    private val dao: TransactionDao
) : TransactionRepository {
    override fun getAllTransactions(): Flow<List<Transaction>> {
        return dao.getAllTransactions().map { list -> list.map { it.toModel() } }
    }

    override fun getTransactionsByWallet(walletId: Long): Flow<List<Transaction>> {
        return dao.getTransactionsByWallet(walletId).map { list -> list.map { it.toModel() } }
    }

    override suspend fun insertTransaction(transaction: Transaction) {
        dao.insertTransaction(transaction.toEntity())
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        dao.updateTransaction(transaction.toEntity())
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        dao.deleteTransaction(transaction.toEntity())
    }

    override suspend fun existsByTransactionId(txnId: String): Boolean {
        return dao.existsByTransactionId(txnId)
    }

    override suspend fun existsByFingerprint(walletId: Long, amount: Double, dateStart: Long, dateEnd: Long, type: String): Boolean {
        return dao.existsByFingerprint(walletId, amount, dateStart, dateEnd, type)
    }
}
