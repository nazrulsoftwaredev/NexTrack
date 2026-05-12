package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.DueDao
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueItem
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

    override fun getDueById(id: Long): Flow<Due?> {
        return dao.getDueWithPaymentsById(id).map { it?.toModel() }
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

    override suspend fun insertDueItem(item: DueItem) {
        dao.insertDueItem(item.toEntity())
    }

    override suspend fun updateDueItem(item: DueItem) {
        dao.updateDueItem(item.toEntity())
    }

    override suspend fun deleteDueItem(item: DueItem) {
        dao.deleteDueItem(item.toEntity())
    }

    override fun getItemsForDue(dueId: Long): Flow<List<DueItem>> {
        return dao.getItemsForDue(dueId).map { list -> list.map { it.toModel() } }
    }

    override suspend fun getOverdueDueCount(now: Long): Int = dao.getOverdueDueCount(now)
    override suspend fun getOverdueTotalRemaining(now: Long): Double = dao.getOverdueTotalRemaining(now) ?: 0.0
    override suspend fun getApproachingDueCount(start: Long, end: Long): Int = dao.getApproachingDueCount(start, end)
}
