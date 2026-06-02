package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.nazrul.nextrack.core.database.entity.NetworkEntity
import com.nazrul.nextrack.core.database.entity.NetworkEntityWithSummary
import com.nazrul.nextrack.core.database.entity.NetworkRelationshipSummary
import kotlinx.coroutines.flow.Flow

@Dao
abstract class NetworkDao {
    @Query("SELECT * FROM network_entities WHERE isDeleted = 0")
    abstract fun getAllEntities(): Flow<List<NetworkEntity>>

    @Query("SELECT id FROM network_entities WHERE isDeleted = 0")
    abstract suspend fun getAllEntityIds(): List<Long>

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
    abstract fun getRelationshipSummaries(): Flow<List<NetworkRelationshipSummary>>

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
    abstract fun getEntitiesWithSummariesPaged(query: String?): PagingSource<Int, NetworkEntityWithSummary>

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
    abstract fun getEntitiesWithSummariesPagedFiltered(query: String?, category: String?): PagingSource<Int, NetworkEntityWithSummary>

    @Query("SELECT * FROM network_entities WHERE id = :id")
    abstract suspend fun getEntityById(id: Long): NetworkEntity?

    @Query("SELECT * FROM network_entities WHERE id = :id")
    abstract fun getEntityFlow(id: Long): Flow<NetworkEntity?>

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
    abstract fun getRecentEntitiesWithSummaries(): Flow<List<NetworkEntityWithSummary>>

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
    abstract fun getActiveEntitiesWithSummaries(): Flow<List<NetworkEntityWithSummary>>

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
    abstract fun getTopEntitiesWithSummaries(): Flow<List<NetworkEntityWithSummary>>

    @Query("""
        SELECT SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END)
        FROM dues d
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
    """)
    abstract fun getTotalReceivable(): Flow<Long?>

    @Query("""
        SELECT SUM(CASE WHEN d.type = 'Payable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE 0 END)
        FROM dues d
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
    """)
    abstract fun getTotalPayable(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM network_entities WHERE isDeleted = 0")
    abstract fun getTotalContactCount(): Flow<Int>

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
    abstract fun getActiveDueCount(): Flow<Int>

    @Query("""
        SELECT SUM(CASE WHEN d.type = 'Receivable' THEN (d.totalAmount - COALESCE(p.paidAmount, 0)) ELSE -(d.totalAmount - COALESCE(p.paidAmount, 0)) END)
        FROM dues d
        LEFT JOIN (
            SELECT dueId, SUM(amount) as paidAmount 
            FROM due_payments 
            GROUP BY dueId
        ) p ON d.id = p.dueId
    """)
    abstract fun getTotalNetworkBalance(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertEntity(entity: NetworkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertEntities(entities: List<NetworkEntity>)

    @Update
    abstract suspend fun updateEntity(entity: NetworkEntity)

    @Delete
    abstract suspend fun deleteEntity(entity: NetworkEntity)

    @Transaction
    open suspend fun upsertIfNewer(entity: NetworkEntity) {
        val localRecord = getEntityById(entity.id)
        if (localRecord == null) {
            insertEntity(entity)
        } else if (entity.updatedAt >= localRecord.updatedAt) {
            if (localRecord.isDeleted && !entity.isDeleted && localRecord.updatedAt > entity.updatedAt) {
                return
            }
            updateEntity(entity)
        }
    }
}
