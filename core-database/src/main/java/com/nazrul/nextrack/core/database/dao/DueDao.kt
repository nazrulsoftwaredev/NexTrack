package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.DueEntity
import com.nazrul.nextrack.core.database.entity.DueItemEntity
import com.nazrul.nextrack.core.database.entity.DuePaymentEntity
import com.nazrul.nextrack.core.database.entity.DueWithPayments
import kotlinx.coroutines.flow.Flow

@Dao
interface DueDao {
    @Transaction
    @Query("SELECT * FROM dues ORDER BY dueDate ASC")
    fun getAllDuesWithPayments(): Flow<List<DueWithPayments>>

    @Transaction
    @Query("SELECT * FROM dues WHERE id = :id")
    fun getDueWithPaymentsById(id: Long): Flow<DueWithPayments?>

    @Transaction
    @Query("SELECT * FROM dues WHERE networkEntityId = :networkEntityId")
    fun getDuesWithPaymentsByClient(networkEntityId: Long): Flow<List<DueWithPayments>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDue(due: DueEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDues(dues: List<DueEntity>)

    @Query("""
        SELECT d.id, d.networkEntityId, d.type, d.totalAmount, d.dueDate, d.status, d.notes,
               COALESCE(SUM(p.amount), 0.0) as paidAmount
        FROM dues d
        LEFT JOIN due_payments p ON d.id = p.dueId
        WHERE d.status != 'Paid'
        GROUP BY d.id
        ORDER BY d.dueDate ASC
    """)
    fun getUnpaidDueSummaries(): Flow<List<DueSummaryResult>>

    @Query("SELECT COUNT(*) FROM dues WHERE status != 'Paid' AND dueDate < :now")
    suspend fun getOverdueDueCount(now: Long): Int

    @Query("SELECT SUM(totalAmount - COALESCE((SELECT SUM(amount) FROM due_payments WHERE dueId = dues.id), 0)) FROM dues WHERE status != 'Paid' AND dueDate < :now")
    suspend fun getOverdueTotalRemaining(now: Long): Double?

    @Query("SELECT COUNT(*) FROM dues WHERE status != 'Paid' AND dueDate BETWEEN :start AND :end")
    suspend fun getApproachingDueCount(start: Long, end: Long): Int

    @Query("""
        SELECT d.id, n.name as personName, 
               (d.totalAmount - COALESCE((SELECT SUM(amount) FROM due_payments WHERE dueId = d.id), 0)) as remainingAmount,
               d.dueDate
        FROM dues d
        INNER JOIN network_entities n ON d.networkEntityId = n.id
        WHERE d.status != 'Paid' AND d.dueDate BETWEEN :start AND :end
        ORDER BY d.dueDate ASC
        LIMIT 5
    """)
    suspend fun getApproachingDueDetails(start: Long, end: Long): List<ApproachingDueResult>

    @Query("SELECT COALESCE(SUM(totalAmount - COALESCE((SELECT SUM(amount) FROM due_payments WHERE dueId = dues.id), 0)), 0) FROM dues WHERE type = 'Receivable' AND status != 'Paid'")
    fun getPendingReceivableTotal(): Flow<Double>

    @Query("SELECT COALESCE(SUM(totalAmount - COALESCE((SELECT SUM(amount) FROM due_payments WHERE dueId = dues.id), 0)), 0) FROM dues WHERE type = 'Payable' AND status != 'Paid'")
    fun getPendingPayableTotal(): Flow<Double>

    @Update
    suspend fun updateDue(due: DueEntity)

    @Delete
    suspend fun deleteDue(due: DueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuePayment(payment: DuePaymentEntity): Long

    @Query("SELECT * FROM due_payments WHERE dueId = :dueId")
    fun getPaymentsForDue(dueId: Long): Flow<List<DuePaymentEntity>>

    // Due Items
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
    val totalAmount: Double,
    val dueDate: Long,
    val status: String,
    val notes: String,
    val paidAmount: Double
)

data class ApproachingDueResult(
    val id: Long,
    val personName: String,
    val remainingAmount: Double,
    val dueDate: Long
)