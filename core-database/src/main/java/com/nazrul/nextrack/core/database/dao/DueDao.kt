package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.nazrul.nextrack.core.database.entity.DueEntity
import com.nazrul.nextrack.core.database.entity.DueItemEntity
import com.nazrul.nextrack.core.database.entity.DuePaymentEntity
import com.nazrul.nextrack.core.database.entity.DueWithPayments
import kotlinx.coroutines.flow.Flow

@Dao
interface DueDao {
    @Transaction
    @Query("SELECT * FROM dues WHERE isDeleted = 0 ORDER BY dueDate ASC")
    fun getAllDuesWithPayments(): Flow<List<DueWithPayments>>

    @Transaction
    @Query("SELECT * FROM dues WHERE isDeleted = 0 ORDER BY dueDate ASC")
    fun getAllDuesPaged(): PagingSource<Int, DueWithPayments>

    @Transaction
    @Query("SELECT * FROM dues WHERE id = :id")
    fun getDueWithPaymentsById(id: Long): Flow<DueWithPayments?>

    @Transaction
    @Query("SELECT * FROM dues WHERE id = :id AND isDeleted = 0")
    suspend fun getDueWithPaymentsByIdAsync(id: Long): DueWithPayments?

    @Transaction
    @Query("SELECT * FROM dues WHERE networkEntityId = :networkEntityId AND isDeleted = 0")
    fun getDuesWithPaymentsByClient(networkEntityId: Long): Flow<List<DueWithPayments>>

    @Transaction
    @Query("SELECT * FROM dues WHERE workLogId = :workLogId AND isDeleted = 0")
    fun getDuesByWorkLogId(workLogId: Long): Flow<List<DueWithPayments>>

    @Query("SELECT * FROM dues WHERE workLogId = :workLogId AND isDeleted = 0")
    suspend fun getDuesByWorkLogIdList(workLogId: Long): List<DueEntity>

    @Query("UPDATE dues SET isDeleted = 1, updatedAt = :now WHERE workLogId = :workLogId")
    suspend fun softDeleteByWorkLogId(workLogId: Long, now: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDue(due: DueEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDues(dues: List<DueEntity>)

    @Query("""
        SELECT d.id, d.networkEntityId, d.type, d.totalAmount, d.dueDate, d.status, d.notes,
               COALESCE(SUM(p.amount), 0) as paidAmount
        FROM dues d
        LEFT JOIN due_payments p ON d.id = p.dueId
        WHERE d.status != 'Paid' AND d.isDeleted = 0
        GROUP BY d.id
        ORDER BY d.dueDate ASC
    """)
    fun getUnpaidDueSummaries(): Flow<List<DueSummaryResult>>

    @Query("SELECT COUNT(*) FROM dues WHERE status != 'Paid' AND dueDate < :now AND isDeleted = 0")
    suspend fun getOverdueDueCount(now: Long): Int

    @Query("SELECT SUM(totalAmount - COALESCE((SELECT SUM(amount) FROM due_payments WHERE dueId = dues.id), 0)) FROM dues WHERE status != 'Paid' AND dueDate < :now AND isDeleted = 0")
    suspend fun getOverdueTotalRemaining(now: Long): Long?

    @Query("SELECT COUNT(*) FROM dues WHERE status != 'Paid' AND dueDate BETWEEN :start AND :end AND isDeleted = 0")
    suspend fun getApproachingDueCount(start: Long, end: Long): Int

    @Query("SELECT COALESCE(SUM(totalAmount - COALESCE((SELECT SUM(amount) FROM due_payments WHERE dueId = dues.id), 0)), 0) FROM dues WHERE type = 'Receivable' AND status != 'Paid' AND isDeleted = 0")
    fun getPendingReceivableTotal(): Flow<Long>

    @Query("SELECT COALESCE(SUM(totalAmount - COALESCE((SELECT SUM(amount) FROM due_payments WHERE dueId = dues.id), 0)), 0) FROM dues WHERE type = 'Payable' AND status != 'Paid' AND isDeleted = 0")
    fun getPendingPayableTotal(): Flow<Long>

    @Update
    suspend fun updateDue(due: DueEntity)

    @Delete
    suspend fun deleteDue(due: DueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuePayment(payment: DuePaymentEntity): Long

    @Query("SELECT * FROM due_payments WHERE dueId = :dueId")
    fun getPaymentsForDue(dueId: Long): Flow<List<DuePaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDueItem(item: DueItemEntity): Long

    @Update
    suspend fun updateDueItem(item: DueItemEntity)

    @Delete
    suspend fun deleteDueItem(item: DueItemEntity)

    @Query("SELECT * FROM due_items WHERE dueId = :dueId ORDER BY addedAt DESC")
    fun getItemsForDue(dueId: Long): Flow<List<DueItemEntity>>
}

data class DueSummaryResult(
    val id: Long,
    val networkEntityId: Long,
    val type: String,
    val totalAmount: Long,
    val dueDate: Long,
    val status: String,
    val notes: String,
    val paidAmount: Long
)
