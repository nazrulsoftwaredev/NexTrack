package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.DueDao
import com.nazrul.nextrack.core.database.dao.WalletDao
import com.nazrul.nextrack.core.database.entity.DueEntity
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueItem
import com.nazrul.nextrack.core.domain.model.DuePayment
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DueRepositoryImpl @Inject constructor(
    private val dao: DueDao,
    private val walletDao: WalletDao,
    private val syncTrigger: SyncTrigger
) : DueRepository {

    private suspend fun Due.withWalletNames(): Due {
        if (paymentHistory.isEmpty()) return this
        val enriched = paymentHistory.map { p ->
            val name = walletDao.getWalletById(p.walletId)?.name ?: ""
            p.copy(walletName = name)
        }
        return copy(paymentHistory = enriched)
    }

    override fun getAllDues(): Flow<List<Due>> {
        return dao.getAllDuesWithPayments().map { list -> list.map { it.toModel().withWalletNames() } }
    }

    override fun getDueById(id: Long): Flow<Due?> {
        return dao.getDueWithPaymentsById(id).map { it?.toModel()?.withWalletNames() }
    }

    override suspend fun getDueByIdAsync(id: Long): Due? {
        return dao.getDueWithPaymentsByIdAsync(id)?.toModel()?.withWalletNames()
    }

    override fun getDuesByClient(networkEntityId: Long): Flow<List<Due>> {
        return dao.getDuesWithPaymentsByClient(networkEntityId).map { list -> list.map { it.toModel().withWalletNames() } }
    }

    override fun getDuesByWorkLogId(workLogId: Long): Flow<List<Due>> {
        return dao.getDuesByWorkLogId(workLogId).map { list -> list.map { it.toModel().withWalletNames() } }
    }

    override suspend fun insertDue(due: Due): Long {
        val entity = due.toEntity().copy(updatedAt = System.currentTimeMillis())
        val id = dao.insertDue(entity)
        syncTrigger.onDataChanged("dues", id.toString(), entity.copy(id = id).toSyncMap())
        return id
    }

    override suspend fun updateDue(due: Due) {
        val entity = due.toEntity().copy(updatedAt = System.currentTimeMillis())
        dao.updateDue(entity)
        syncTrigger.onDataChanged("dues", entity.id.toString(), entity.toSyncMap())
    }

    override suspend fun deleteDue(due: Due) {
        val entity = due.toEntity().copy(isDeleted = true, updatedAt = System.currentTimeMillis())
        dao.updateDue(entity)
        syncTrigger.onDataChanged("dues", entity.id.toString(), entity.toSyncMap())
    }

    override suspend fun recordPayment(payment: DuePayment) {
        val id = dao.insertDuePayment(payment.toEntity())
        syncTrigger.onDataChanged("due_payments", id.toString(), mapOf(
            "id" to id, "dueId" to payment.dueId, "walletId" to payment.walletId,
            "amount" to Money.toCents(payment.amount), "paidAt" to payment.paidAt, "note" to payment.note
        ))
    }

    override fun getPaymentsForDue(dueId: Long): Flow<List<DuePayment>> {
        return dao.getPaymentsForDue(dueId).map { list ->
            list.map { entity ->
                val walletName = walletDao.getWalletById(entity.walletId)?.name ?: ""
                entity.toModel().copy(walletName = walletName)
            }
        }
    }

    override suspend fun insertDueItem(item: DueItem) {
        val id = dao.insertDueItem(item.toEntity())
        syncTrigger.onDataChanged("due_items", id.toString(), mapOf(
            "id" to id, "dueId" to item.dueId, "name" to item.name,
            "quantity" to item.quantity, "unitPrice" to Money.toCents(item.unitPrice), "addedAt" to item.addedAt, "isPaid" to item.isPaid
        ))
    }

    override suspend fun updateDueItem(item: DueItem) {
        dao.updateDueItem(item.toEntity())
        syncTrigger.onDataChanged("due_items", item.id.toString(), mapOf(
            "id" to item.id, "dueId" to item.dueId, "name" to item.name,
            "quantity" to item.quantity, "unitPrice" to Money.toCents(item.unitPrice), "addedAt" to item.addedAt, "isPaid" to item.isPaid
        ))
    }

    override suspend fun deleteDueItem(item: DueItem) {
        dao.deleteDueItem(item.toEntity())
        syncTrigger.onDataDeleted("due_items", item.id.toString())
    }

    override fun getItemsForDue(dueId: Long): Flow<List<DueItem>> {
        return dao.getItemsForDue(dueId).map { list -> list.map { it.toModel() } }
    }

    override suspend fun getOverdueDueCount(now: Long): Int = dao.getOverdueDueCount(now)
    override suspend fun getOverdueTotalRemaining(now: Long): Double = Money.toAmount(dao.getOverdueTotalRemaining(now) ?: 0)
    override suspend fun getApproachingDueCount(start: Long, end: Long): Int = dao.getApproachingDueCount(start, end)

    override fun getPendingReceivableTotal(): Flow<Double> = dao.getPendingReceivableTotal().map { Money.toAmount(it) }
    override fun getPendingPayableTotal(): Flow<Double> = dao.getPendingPayableTotal().map { Money.toAmount(it) }

    private fun DueEntity.toSyncMap(): Map<String, Any?> = mapOf(
        "id" to id, "networkEntityId" to networkEntityId, "type" to type,
        "subType" to subType, "totalAmount" to totalAmount, "dueDate" to dueDate,
        "status" to status, "notes" to notes, "workLogId" to workLogId,
        "updatedAt" to updatedAt, "isDeleted" to isDeleted
    )
}
