package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.DueDao
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DuePayment
import com.nazrul.nextrack.core.domain.repository.DueRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DueRepositoryImpl @Inject constructor(
    private val dao: DueDao
) : DueRepository {
    override fun getAllDues(): Flow<List<Due>> {
        return dao.getAllDuesWithPayments().map { list -> list.map { it.toModel() } }
    }

    override fun getDuesByClient(networkEntityId: Long): Flow<List<Due>> {
        return dao.getDuesWithPaymentsByClient(networkEntityId).map { list -> list.map { it.toModel() } }
    }

    override suspend fun insertDue(due: Due) {
        dao.insertDue(due.toEntity())
    }

    override suspend fun updateDue(due: Due) {
        dao.updateDue(due.toEntity())
    }

    override suspend fun deleteDue(due: Due) {
        dao.deleteDue(due.toEntity())
    }

    override suspend fun recordPayment(payment: DuePayment) {
        dao.insertDuePayment(payment.toEntity())
    }

    override fun getPaymentsForDue(dueId: Long): Flow<List<DuePayment>> {
        return dao.getPaymentsForDue(dueId).map { list -> list.map { it.toModel() } }
    }
}
