package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueItem
import com.nazrul.nextrack.core.domain.model.DuePayment
import kotlinx.coroutines.flow.Flow

interface DueRepository {
    fun getAllDues(): Flow<List<Due>>
    fun getDueById(id: Long): Flow<Due?>
    suspend fun getDueByIdAsync(id: Long): Due?
    fun getDuesByClient(networkEntityId: Long): Flow<List<Due>>
    fun getDuesByWorkLogId(workLogId: Long): Flow<List<Due>>
    suspend fun insertDue(due: Due): Long
    suspend fun updateDue(due: Due)
    suspend fun deleteDue(due: Due)
    suspend fun recordPayment(payment: DuePayment)
    fun getPaymentsForDue(dueId: Long): Flow<List<DuePayment>>

    // Items
    suspend fun insertDueItem(item: DueItem)
    suspend fun updateDueItem(item: DueItem)
    suspend fun deleteDueItem(item: DueItem)
    fun getItemsForDue(dueId: Long): Flow<List<DueItem>>

    // Summary queries for workers
    suspend fun getOverdueDueCount(now: Long): Int
    suspend fun getOverdueTotalRemaining(now: Long): Double
    suspend fun getApproachingDueCount(start: Long, end: Long): Int

    // Aggregate totals (no full list load)
    fun getPendingReceivableTotal(): Flow<Double>
    fun getPendingPayableTotal(): Flow<Double>
}
