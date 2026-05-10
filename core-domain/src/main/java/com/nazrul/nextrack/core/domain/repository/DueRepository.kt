package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DuePayment
import kotlinx.coroutines.flow.Flow

interface DueRepository {
    fun getAllDues(): Flow<List<Due>>
    fun getDuesByClient(networkEntityId: Long): Flow<List<Due>>
    suspend fun insertDue(due: Due)
    suspend fun updateDue(due: Due)
    suspend fun deleteDue(due: Due)
    suspend fun recordPayment(payment: DuePayment)
    fun getPaymentsForDue(dueId: Long): Flow<List<DuePayment>>
}
