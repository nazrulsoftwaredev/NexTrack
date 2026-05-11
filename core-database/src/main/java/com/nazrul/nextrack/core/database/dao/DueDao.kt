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
    suspend fun insertDue(due: DueEntity)

    @Update
    suspend fun updateDue(due: DueEntity)

    @Delete
    suspend fun deleteDue(due: DueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuePayment(payment: DuePaymentEntity)

    @Query("SELECT * FROM due_payments WHERE dueId = :dueId")
    fun getPaymentsForDue(dueId: Long): Flow<List<DuePaymentEntity>>

    // Due Items
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDueItem(item: DueItemEntity)

    @Update
    suspend fun updateDueItem(item: DueItemEntity)

    @Delete
    suspend fun deleteDueItem(item: DueItemEntity)

    @Query("SELECT * FROM due_items WHERE dueId = :dueId ORDER BY addedAt DESC")
    fun getItemsForDue(dueId: Long): Flow<List<DueItemEntity>>
}
