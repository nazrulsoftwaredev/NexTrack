package com.nazrul.nextrack.core.sync.manager

import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.entity.*
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized FK-safe insert logic for all sync paths (listeners, downloads, orchestrator).
 * Ensures parent records exist before inserting child records to prevent FK constraint failures.
 */
@Singleton
class SafeInsertHelper @Inject constructor(
    private val database: AppDatabase
) {
    private val knownWalletIds = ConcurrentHashMap.newKeySet<Long>()
    private val knownNetworkIds = ConcurrentHashMap.newKeySet<Long>()
    private val knownWorkLogIds = ConcurrentHashMap.newKeySet<Long>()

    suspend fun insertTransaction(tx: TransactionEntity) {
        ensureWalletExists(tx.walletId)
        tx.networkEntityId?.let { ensureNetworkEntityExists(it) }
        tx.workLogId?.let { ensureWorkLogExists(it) }
        database.transactionDao().upsertIfNewer(tx)
    }

    suspend fun insertWorkLog(workLog: WorkLogEntity) {
        ensureNetworkEntityExists(workLog.networkEntityId)
        database.workLogDao().upsertIfNewer(workLog)
        knownWorkLogIds.add(workLog.id)
    }

    suspend fun insertDue(due: DueEntity) {
        ensureNetworkEntityExists(due.networkEntityId)
        due.workLogId?.let { ensureWorkLogExists(it) }
        database.dueDao().upsertIfNewer(due)
    }

    suspend fun insertDueItem(item: DueItemEntity) {
        repeat(3) { attempt ->
            try {
                database.dueDao().insertDueItem(item)
                return
            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                if (attempt < 2) kotlinx.coroutines.delay(500L * (attempt + 1))
            }
        }
        Timber.w("SafeInsert: Failed due_item ${item.id}: due ${item.dueId} missing")
    }

    suspend fun insertDuePayment(payment: DuePaymentEntity) {
        ensureWalletExists(payment.walletId)
        repeat(3) { attempt ->
            try {
                database.dueDao().insertDuePayment(payment)
                return
            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                if (attempt < 2) kotlinx.coroutines.delay(500L * (attempt + 1))
            }
        }
        Timber.w("SafeInsert: Failed due_payment ${payment.id}: due ${payment.dueId} missing")
    }

    suspend fun insertWorkflowStep(step: WorkflowStepEntity) {
        repeat(3) { attempt ->
            try {
                database.workflowDao().insertSteps(listOf(step))
                return
            } catch (e: Exception) {
                if (attempt < 2) kotlinx.coroutines.delay(500L * (attempt + 1))
            }
        }
        Timber.w("SafeInsert: Failed workflow_step ${step.id}: template ${step.templateId} missing")
    }

    suspend fun insertWorkLogStep(step: WorkLogStepEntity) {
        ensureWorkLogExists(step.workLogId)
        database.workLogStepDao().upsertIfNewer(step)
    }

    private suspend fun ensureWalletExists(walletId: Long) {
        if (walletId in knownWalletIds) return
        if (database.walletDao().getWalletById(walletId) != null) {
            knownWalletIds.add(walletId)
            return
        }
        database.walletDao().upsertIfNewer(WalletEntity(
            id = walletId, name = "Deleted Wallet", type = "Unknown",
            isDefault = false, isRemovable = true, isDeleted = true,
            updatedAt = 0L // Placeholder
        ))
        knownWalletIds.add(walletId)
    }

    private suspend fun ensureNetworkEntityExists(id: Long) {
        if (id in knownNetworkIds) return
        if (database.networkDao().getEntityById(id) != null) {
            knownNetworkIds.add(id)
            return
        }
        // Use the actual id as-is; autoGenerate only fires when id == 0,
        // so any real FK id (including PLACEHOLDER_NETWORK_ID) is stored as provided.
        database.networkDao().upsertIfNewer(NetworkEntity(
            id = id, name = "Unknown Contact", phone = "",
            relationshipType = "Unknown", isDeleted = true,
            updatedAt = 0L // Placeholder
        ))
        knownNetworkIds.add(id)
    }

    private suspend fun ensureWorkLogExists(id: Long) {
        if (id in knownWorkLogIds) return
        if (database.workLogDao().getWorkLogByIdRaw(id) != null) {
            knownWorkLogIds.add(id)
            return
        }
        ensureNetworkEntityExists(PLACEHOLDER_NETWORK_ID)
        database.workLogDao().insertWorkLog(WorkLogEntity(
            id = id, networkEntityId = PLACEHOLDER_NETWORK_ID, title = "Unknown Work Log",
            category = "Unknown", date = System.currentTimeMillis(),
            status = "Unknown", isDeleted = true,
            updatedAt = 0L // Placeholder
        ))
        knownWorkLogIds.add(id)
    }

    companion object {
        // Non-zero sentinel so Room stores it with this exact id (autoGenerate skips id=0 only)
        private const val PLACEHOLDER_NETWORK_ID = Long.MAX_VALUE
    }

    /** Call on user sign-out to clear cached IDs */
    fun clearCaches() {
        knownWalletIds.clear()
        knownNetworkIds.clear()
        knownWorkLogIds.clear()
    }
}
