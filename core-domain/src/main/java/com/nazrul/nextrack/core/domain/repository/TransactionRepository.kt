package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.Transaction
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun getAllTransactions(): Flow<List<Transaction>>
    fun getTransactionsByWallet(walletId: Long): Flow<List<Transaction>>
    suspend fun insertTransaction(transaction: Transaction)
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transaction: Transaction)
    suspend fun existsByTransactionId(txnId: String): Boolean
    suspend fun existsByFingerprint(walletId: Long, amount: Double, dateStart: Long, dateEnd: Long, type: String): Boolean
}
