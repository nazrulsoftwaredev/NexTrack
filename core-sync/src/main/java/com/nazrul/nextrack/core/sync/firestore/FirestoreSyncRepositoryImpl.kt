package com.nazrul.nextrack.core.sync.firestore

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.dao.SyncMetadataDao
import com.nazrul.nextrack.core.database.entity.*
import com.nazrul.nextrack.core.domain.repository.FirestoreSyncRepository
import com.nazrul.nextrack.core.domain.sync.SyncErrorInfo
import com.nazrul.nextrack.core.domain.sync.SyncStatus
import com.nazrul.nextrack.core.sync.manager.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreSyncRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
    private val database: AppDatabase,
    private val listenerManager: ListenerManager,
    private val uploadManager: UploadManager,
    private val downloadManager: DownloadManager,
    private val retryManager: RetryManager,
    private val syncMetadataDao: SyncMetadataDao
) : FirestoreSyncRepository {

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    override val syncStatus: Flow<SyncStatus> = _syncStatus.asStateFlow()

    private var scope: CoroutineScope? = null

    private fun requireUid(): String =
        firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Not authenticated")

    private fun ensureScope(): CoroutineScope {
        if (scope == null) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        }
        return scope!!
    }

    // --- Public API ---

    override suspend fun backupToFirestore(): Result<Unit> {
        val uid = requireUid()
        _syncStatus.value = SyncStatus.Uploading("all", 0f)

        return try {
            val batches = buildUploadBatches()
            uploadManager.uploadAll(uid, batches, _syncStatus).getOrThrow()
            uploadManager.processPendingQueue(uid)
            updateSyncMetadata(uid)

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Backup failed")
            _syncStatus.value = SyncStatus.Error(SyncErrorInfo(
                message = e.message ?: "Backup failed",
                cause = e
            ))
            Result.failure(e)
        }
    }

    override suspend fun restoreFromFirestore(): Result<Unit> {
        val uid = requireUid()
        _syncStatus.value = SyncStatus.Downloading("all", 0f)

        return try {
            // Stop listeners during restore to prevent race conditions
            listenerManager.stopAll()

            downloadManager.safeRestore(uid, buildRestoreConfigs(), _syncStatus).getOrThrow()

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Restore failed")
            _syncStatus.value = SyncStatus.Error(SyncErrorInfo(
                message = e.message ?: "Restore failed",
                cause = e
            ))
            Result.failure(e)
        }
    }

    override suspend fun initialSync(): Result<Unit> {
        val uid = requireUid()
        _syncStatus.value = SyncStatus.Downloading("all", 0f)

        return try {
            // Download in FK dependency order
            val configs = buildDownloadConfigs()
            configs.forEach { config ->
                downloadManager.downloadFull(uid, config, _syncStatus)
            }

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Initial sync failed")
            _syncStatus.value = SyncStatus.Error(SyncErrorInfo(
                message = e.message ?: "Initial sync failed",
                cause = e
            ))
            Result.failure(e)
        }
    }

    override fun startRealtimeSync() {
        val uid = firebaseAuth.currentUser?.uid ?: return

        // Don't restart if already syncing for this user
        if (listenerManager.isActive && listenerManager.activeSessionUid == uid) return

        val activeScope = ensureScope()

        activeScope.launch {
            // Only download wallet + network_entities for immediate dashboard display
            try {
                val configs = buildDownloadConfigs()
                val critical = configs.filter {
                    it.collection in setOf(FirestoreConstants.WALLETS, FirestoreConstants.NETWORK_ENTITIES)
                }
                critical.forEach { downloadManager.downloadFull(uid, it, _syncStatus) }
            } catch (e: Exception) {
                Timber.e(e, "Critical sync failed")
            }
            // Start listeners for real-time changes (lightweight)
            if (firebaseAuth.currentUser?.uid == uid) {
                listenerManager.startListeners(uid, activeScope, buildListenerConfigs())
            }
        }
    }

    override fun stopRealtimeSync() {
        listenerManager.stopAll()
    }

    override suspend fun deleteAllUserData(): Result<Unit> {
        val uid = requireUid()
        return try {
            val userDoc = firestore.collection(FirestoreConstants.USERS_COLLECTION).document(uid)
            val collections = ALL_COLLECTIONS + FirestoreConstants.METADATA

            collections.forEach { col ->
                val docs = userDoc.collection(col).get().await()
                docs.documents.chunked(500).forEach { chunk ->
                    val batch = firestore.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }

            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to delete user data")
            Result.failure(e)
        }
    }

    fun destroy() {
        listenerManager.stopAll()
        scope?.cancel()
        scope = null
    }

    // --- Configuration builders ---

    private suspend fun buildUploadBatches(): List<UploadBatch> = listOf(
        UploadBatch(FirestoreConstants.WALLETS,
            database.walletDao().getAllWallets().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.NETWORK_ENTITIES,
            database.networkDao().getAllEntities().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.WORK_LOGS,
            database.workLogDao().getAllWorkLogs().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.TRANSACTIONS,
            database.transactionDao().getAllTransactions().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.DUES,
            database.dueDao().getAllDuesWithPayments().first().map { it.due.id.toString() to it.due.toMap() }),
        UploadBatch(FirestoreConstants.DUE_ITEMS,
            database.dueDao().getAllDuesWithPayments().first().flatMap { dueWP ->
                database.dueDao().getItemsForDue(dueWP.due.id).first().map { it.id.toString() to it.toMap() }
            }),
        UploadBatch(FirestoreConstants.DUE_PAYMENTS,
            database.dueDao().getAllDuesWithPayments().first().flatMap { dueWP ->
                dueWP.payments.map { it.id.toString() to it.toMap() }
            }),
        UploadBatch(FirestoreConstants.TIMELINE,
            database.timelineDao().getAllTimelineEntries().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.GOALS,
            database.goalDao().getAllGoals().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.ITEMS,
            database.itemDao().getAllItems().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.NOTIFICATIONS,
            database.notificationDao().getAllNotifications().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.ANALYTICS,
            database.analyticsDao().getAllAnalytics().first().map { it.key to it.toMap() }),
        UploadBatch(FirestoreConstants.WORKFLOW_TEMPLATES,
            database.workflowDao().getAllTemplateEntitiesSync().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.WORKFLOW_STEPS,
            database.workflowDao().getAllTemplateEntitiesSync().flatMap { t ->
                database.workflowDao().getStepsForTemplateSync(t.id).map { it.id.toString() to it.toMap() }
            }),
        UploadBatch(FirestoreConstants.WORK_LOG_STEPS,
            database.workLogDao().getAllWorkLogs().first().flatMap { wl ->
                database.workLogStepDao().getStepsForWorkLog(wl.id).first().map { it.id.toString() to it.toMap() }
            })
    )

    private fun buildDownloadConfigs(): List<DownloadConfig<Any>> = listOf(
        // Parent entities first (no FK dependencies)
        downloadConfig(FirestoreConstants.WALLETS, { it.toWalletEntity() }, { database.walletDao().insertWallet(it as WalletEntity) }),
        downloadConfig(FirestoreConstants.NETWORK_ENTITIES, { it.toNetworkEntity() }, { database.networkDao().insertEntity(it as NetworkEntity) }),
        downloadConfig(FirestoreConstants.WORKFLOW_TEMPLATES, { it.toWorkflowTemplateEntity() }, { database.workflowDao().insertTemplate(it as WorkflowTemplateEntity) }),
        // Child entities (depend on parents) — with FK-safe inserts
        downloadConfig(FirestoreConstants.WORK_LOGS, { it.toWorkLogEntity() }, { database.workLogDao().upsertIfNewer(it as WorkLogEntity) },
            dependsOn = listOf(FirestoreConstants.NETWORK_ENTITIES)),
        downloadConfig(FirestoreConstants.TRANSACTIONS, { it.toTransactionEntity() }, { safeInsertTransaction(it as TransactionEntity) },
            dependsOn = listOf(FirestoreConstants.WALLETS, FirestoreConstants.NETWORK_ENTITIES)),
        downloadConfig(FirestoreConstants.DUES, { it.toDueEntity() }, { database.dueDao().insertDue(it as DueEntity) },
            dependsOn = listOf(FirestoreConstants.NETWORK_ENTITIES)),
        downloadConfig(FirestoreConstants.DUE_ITEMS, { it.toDueItemEntity() }, { database.dueDao().insertDueItem(it as DueItemEntity) },
            dependsOn = listOf(FirestoreConstants.DUES)),
        downloadConfig(FirestoreConstants.DUE_PAYMENTS, { it.toDuePaymentEntity() }, { safeInsertDuePayment(it as DuePaymentEntity) },
            dependsOn = listOf(FirestoreConstants.DUES, FirestoreConstants.WALLETS)),
        downloadConfig(FirestoreConstants.WORKFLOW_STEPS, { it.toWorkflowStepEntity() }, { safeInsertWorkflowStep(it as WorkflowStepEntity) },
            dependsOn = listOf(FirestoreConstants.WORKFLOW_TEMPLATES)),
        downloadConfig(FirestoreConstants.WORK_LOG_STEPS, { it.toWorkLogStepEntity() }, { database.workLogStepDao().insertStep(it as WorkLogStepEntity) },
            dependsOn = listOf(FirestoreConstants.WORK_LOGS)),
        downloadConfig(FirestoreConstants.TIMELINE, { it.toTimelineEntity() }, { database.timelineDao().insertTimelineEntry(it as TimelineEntity) }),
        downloadConfig(FirestoreConstants.GOALS, { it.toGoalEntity() }, { database.goalDao().insertGoal(it as GoalEntity) }),
        downloadConfig(FirestoreConstants.ITEMS, { it.toItemEntity() }, { database.itemDao().insertItem(it as ItemEntity) }),
        downloadConfig(FirestoreConstants.NOTIFICATIONS, { it.toNotificationEntity() }, { database.notificationDao().insertNotification(it as NotificationEntity) }),
        downloadConfig(FirestoreConstants.ANALYTICS, { it.toAnalyticsEntity() }, { database.analyticsDao().insertAnalytics(it as AnalyticsEntity) })
    )

    private fun buildRestoreConfigs(): List<DownloadConfig<Any>> = buildDownloadConfigs()

    @Suppress("UNCHECKED_CAST")
    private fun <T> downloadConfig(
        collection: String,
        mapper: (com.google.firebase.firestore.DocumentSnapshot) -> T,
        insert: suspend (Any) -> Unit,
        dependsOn: List<String> = emptyList()
    ): DownloadConfig<Any> = DownloadConfig(
        collection = collection,
        mapper = mapper as (com.google.firebase.firestore.DocumentSnapshot) -> Any,
        insert = insert,
        dependsOn = dependsOn
    )

    private fun buildListenerConfigs(): List<CollectionListener<Any>> = listOf(
        listenerConfig(FirestoreConstants.WALLETS, { it.toWalletEntity() }, { database.walletDao().insertWallet(it as WalletEntity) }),
        listenerConfig(FirestoreConstants.NETWORK_ENTITIES, { it.toNetworkEntity() }, { database.networkDao().insertEntity(it as NetworkEntity) }),
        listenerConfig(FirestoreConstants.TRANSACTIONS, { it.toTransactionEntity() }, { safeInsertTransaction(it as TransactionEntity) }),
        listenerConfig(FirestoreConstants.WORK_LOGS, { it.toWorkLogEntity() }, { database.workLogDao().upsertIfNewer(it as WorkLogEntity) }),
        listenerConfig(FirestoreConstants.DUES, { it.toDueEntity() }, { database.dueDao().insertDue(it as DueEntity) }),
        listenerConfig(FirestoreConstants.DUE_ITEMS, { it.toDueItemEntity() }, { database.dueDao().insertDueItem(it as DueItemEntity) }),
        listenerConfig(FirestoreConstants.DUE_PAYMENTS, { it.toDuePaymentEntity() }, { safeInsertDuePayment(it as DuePaymentEntity) }),
        listenerConfig(FirestoreConstants.TIMELINE, { it.toTimelineEntity() }, { database.timelineDao().insertTimelineEntry(it as TimelineEntity) }),
        listenerConfig(FirestoreConstants.GOALS, { it.toGoalEntity() }, { database.goalDao().insertGoal(it as GoalEntity) }),
        listenerConfig(FirestoreConstants.ITEMS, { it.toItemEntity() }, { database.itemDao().insertItem(it as ItemEntity) }),
        listenerConfig(FirestoreConstants.NOTIFICATIONS, { it.toNotificationEntity() }, { database.notificationDao().insertNotification(it as NotificationEntity) }),
        listenerConfig(FirestoreConstants.ANALYTICS, { it.toAnalyticsEntity() }, { database.analyticsDao().insertAnalytics(it as AnalyticsEntity) })
    )

    @Suppress("UNCHECKED_CAST")
    private fun <T> listenerConfig(
        collection: String,
        mapper: (com.google.firebase.firestore.DocumentSnapshot) -> T,
        onUpsert: suspend (Any) -> Unit
    ): CollectionListener<Any> = CollectionListener(
        collection = collection,
        mapper = mapper as (com.google.firebase.firestore.DocumentSnapshot) -> Any,
        onUpsert = onUpsert
    )

    // --- FK-safe insert helpers ---

    private val knownWalletIds = mutableSetOf<Long>()

    private suspend fun safeInsertTransaction(tx: TransactionEntity) {
        ensureWalletExists(tx.walletId)
        database.transactionDao().insertTransaction(tx)
    }

    private suspend fun safeInsertDuePayment(payment: DuePaymentEntity) {
        ensureWalletExists(payment.walletId)
        repeat(3) { attempt ->
            try {
                database.dueDao().insertDuePayment(payment)
                return
            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                if (attempt < 2) kotlinx.coroutines.delay(500L * (attempt + 1))
            }
        }
        Timber.w("Failed to insert due_payment ${payment.id}: due ${payment.dueId} not found after retries")
    }

    private suspend fun safeInsertWorkflowStep(step: WorkflowStepEntity) {
        // Retry up to 3 times with delay — template may arrive from its own listener
        repeat(3) { attempt ->
            try {
                database.workflowDao().insertSteps(listOf(step))
                return
            } catch (e: Exception) {
                if (attempt < 2) kotlinx.coroutines.delay(500L * (attempt + 1))
            }
        }
        Timber.w("Failed to insert workflow step ${step.id}: template ${step.templateId} not found after retries")
    }

    private suspend fun ensureWalletExists(walletId: Long) {
        if (walletId in knownWalletIds) return
        // Check DB directly — the wallet may have been created after cache was built
        val existing = database.walletDao().getWalletById(walletId)
        if (existing != null) {
            knownWalletIds.add(walletId)
            return
        }
        // Create placeholder for truly orphaned FK reference
        database.walletDao().insertWallet(
            WalletEntity(
                id = walletId,
                name = "Deleted Wallet",
                type = "Unknown",
                isDefault = false,
                isRemovable = true,
                isDeleted = true
            )
        )
        knownWalletIds.add(walletId)
        Timber.d("Created placeholder wallet $walletId for orphaned reference")
    }

    private suspend fun updateSyncMetadata(uid: String) {
        firestore.collection(FirestoreConstants.USERS_COLLECTION)
            .document(uid)
            .collection(FirestoreConstants.METADATA)
            .document(FirestoreConstants.SYNC_INFO_DOC)
            .set(mapOf(
                "lastBackupTimestamp" to System.currentTimeMillis(),
                "appVersion" to "1.0"
            ), com.google.firebase.firestore.SetOptions.merge()).await()
    }

    companion object {
        private val ALL_COLLECTIONS = listOf(
            FirestoreConstants.WALLETS, FirestoreConstants.TRANSACTIONS,
            FirestoreConstants.NETWORK_ENTITIES, FirestoreConstants.WORK_LOGS,
            FirestoreConstants.DUES, FirestoreConstants.DUE_ITEMS,
            FirestoreConstants.DUE_PAYMENTS, FirestoreConstants.TIMELINE,
            FirestoreConstants.GOALS, FirestoreConstants.ITEMS,
            FirestoreConstants.NOTIFICATIONS, FirestoreConstants.ANALYTICS,
            FirestoreConstants.WORKFLOW_TEMPLATES, FirestoreConstants.WORKFLOW_STEPS,
            FirestoreConstants.WORK_LOG_STEPS
        )
    }
}
