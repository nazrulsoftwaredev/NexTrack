package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.nazrul.nextrack.core.database.entity.NetworkEntity
import com.nazrul.nextrack.core.database.entity.NetworkEntityWithSummary
import com.nazrul.nextrack.core.database.entity.NetworkRelationshipSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface NetworkDao {
    @Query("SELECT * FROM network_entities WHERE isDeleted = 0")
    fun getAllEntities(): Flow<List<NetworkEntity>>

    @Query("""
        SELECT 
            n.id as entityId,
            SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalReceivable,
            SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalPayable,
            MAX(d.dueDate) as lastActivity,
            COUNT(DISTINCT d.id) as transactionCount,
            (SELECT totalAmount FROM dues WHERE networkEntityId = n.id ORDER BY dueDate DESC LIMIT 1) as lastTransactionAmount
        FROM network_entities n
        LEFT JOIN dues d ON n.id = d.networkEntityId
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
        GROUP BY n.id
    """)
    fun getRelationshipSummaries(): Flow<List<NetworkRelationshipSummary>>

    @Transaction
    @Query("""
        SELECT 
            n.*,
            SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalReceivable,
            SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalPayable,
            MAX(d.dueDate) as lastActivity,
            COUNT(DISTINCT d.id) as transactionCount,
            (SELECT totalAmount FROM dues WHERE networkEntityId = n.id ORDER BY dueDate DESC LIMIT 1) as lastTransactionAmount
        FROM network_entities n
        LEFT JOIN dues d ON n.id = d.networkEntityId
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
        WHERE n.isDeleted = 0
          AND (:query IS NULL OR n.id IN (SELECT rowid FROM network_entities_fts WHERE network_entities_fts MATCH :query))
        GROUP BY n.id
        ORDER BY n.name ASC
    """)
    fun getEntitiesWithSummariesPaged(query: String?): PagingSource<Int, NetworkEntityWithSummary>

    @Transaction
    @Query("""
        SELECT 
            n.*,
            SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalReceivable,
            SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalPayable,
            MAX(d.dueDate) as lastActivity,
            COUNT(DISTINCT d.id) as transactionCount,
            (SELECT totalAmount FROM dues WHERE networkEntityId = n.id ORDER BY dueDate DESC LIMIT 1) as lastTransactionAmount
        FROM network_entities n
        LEFT JOIN dues d ON n.id = d.networkEntityId
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
        WHERE n.isDeleted = 0
          AND (:query IS NULL OR n.id IN (SELECT rowid FROM network_entities_fts WHERE network_entities_fts MATCH :query))
          AND (:category IS NULL OR n.relationshipType = :category)
        GROUP BY n.id
        ORDER BY n.name ASC
    """)
    fun getEntitiesWithSummariesPagedFiltered(query: String?, category: String?): PagingSource<Int, NetworkEntityWithSummary>

    @Query("SELECT * FROM network_entities WHERE id = :id")
    suspend fun getEntityById(id: Long): NetworkEntity?

    @Query("SELECT * FROM network_entities WHERE id = :id")
    fun getEntityFlow(id: Long): Flow<NetworkEntity?>

    @Transaction
    @Query("""
        SELECT 
            n.*,
            SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalReceivable,
            SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalPayable,
            MAX(d.dueDate) as lastActivity,
            COUNT(DISTINCT d.id) as transactionCount,
            (SELECT totalAmount FROM dues WHERE networkEntityId = n.id ORDER BY dueDate DESC LIMIT 1) as lastTransactionAmount
        FROM network_entities n
        LEFT JOIN dues d ON n.id = d.networkEntityId
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
        WHERE n.isDeleted = 0
        GROUP BY n.id
        ORDER BY COALESCE(lastActivity, n.createdAt) DESC
        LIMIT 10
    """)
    fun getRecentEntitiesWithSummaries(): Flow<List<NetworkEntityWithSummary>>

    @Transaction
    @Query("""
        SELECT 
            n.*,
            SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalReceivable,
            SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalPayable,
            MAX(d.dueDate) as lastActivity,
            COUNT(DISTINCT d.id) as transactionCount,
            (SELECT totalAmount FROM dues WHERE networkEntityId = n.id ORDER BY dueDate DESC LIMIT 1) as lastTransactionAmount
        FROM network_entities n
        LEFT JOIN dues d ON n.id = d.networkEntityId
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
        WHERE n.isDeleted = 0
        GROUP BY n.id
        HAVING (totalReceivable - totalPayable) != 0
        ORDER BY ABS(totalReceivable - totalPayable) DESC
        LIMIT 20
    """)
    fun getActiveEntitiesWithSummaries(): Flow<List<NetworkEntityWithSummary>>

    @Transaction
    @Query("""
        SELECT 
            n.*,
            SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalReceivable,
            SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END) as totalPayable,
            MAX(d.dueDate) as lastActivity,
            COUNT(DISTINCT d.id) as transactionCount,
            (SELECT totalAmount FROM dues WHERE networkEntityId = n.id ORDER BY dueDate DESC LIMIT 1) as lastTransactionAmount
        FROM network_entities n
        LEFT JOIN dues d ON n.id = d.networkEntityId
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
        WHERE n.isDeleted = 0
        GROUP BY n.id
        ORDER BY n.totalBusinessValue DESC
        LIMIT 10
    """)
    fun getTopEntitiesWithSummaries(): Flow<List<NetworkEntityWithSummary>>

    @Query("""
        SELECT SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END)
        FROM dues d
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
    """)
    fun getTotalReceivable(): Flow<Long?>

    @Query("""
        SELECT SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END)
        FROM dues d
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
    """)
    fun getTotalPayable(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM network_entities WHERE isDeleted = 0")
    fun getTotalContactCount(): Flow<Int>

    @Query("""
        SELECT COUNT(DISTINCT d.networkEntityId)
        FROM dues d
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
        WHERE (d.totalAmount - COALESCE(p.paidAmount, 0)) > 0
    """)
    fun getActiveDueCount(): Flow<Int>

    @Query("""
        SELECT SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE -(d.totalAmount - COALESCE(p.paidAmount, 0)) END)
        FROM dues d
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
    """)
    fun getTotalNetworkBalance(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntity(entity: NetworkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntities(entities: List<NetworkEntity>)

    @Update
    suspend fun updateEntity(entity: NetworkEntity)

    @Delete
    suspend fun deleteEntity(entity: NetworkEntity)
}
