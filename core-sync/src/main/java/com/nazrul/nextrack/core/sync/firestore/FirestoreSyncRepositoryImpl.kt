package com.nazrul.nextrack.core.sync.firestore

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.util.concurrent.atomic.AtomicReference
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
    private val syncMetadataDao: SyncMetadataDao,
    private val safeInsert: SafeInsertHelper
) : FirestoreSyncRepository {

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    override val syncStatus: Flow<SyncStatus> = _syncStatus.asStateFlow()

    // Explicitly safe atomic scope holding reference for multi-threaded access layers
    private val activeCoroutineScope = AtomicReference<CoroutineScope?>(null)

    private fun requireUid(): String =
        firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Operation failed: User authentication missing")

    private fun obtainThreadSafeScope(): CoroutineScope {
        while (true) {
            val currentScope = activeCoroutineScope.get()
            if (currentScope != null) return currentScope
            val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            if (activeCoroutineScope.compareAndSet(null, newScope)) {
                return newScope
            } else {
                newScope.cancel()
            }
        }
    }

    // --- Public API ---

    override suspend fun backupToFirestore(): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = runCatching { requireUid() }.getOrElse { return@withContext Result.failure(it) }
        _syncStatus.value = SyncStatus.Uploading(ALL_COLLECTIONS_IDENTIFIER, 0f)

        return@withContext try {
            val batches = buildUploadBatches()
            uploadManager.uploadAll(uid, batches, _syncStatus).getOrThrow()
            uploadManager.processPendingQueue(uid)
            updateSyncMetadata(uid)

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Cloud backup execution failure triggered")
            _syncStatus.value = SyncStatus.Error(SyncErrorInfo(message = e.message ?: "Backup failed", cause = e))
            Result.failure(e)
        }
    }

    override suspend fun restoreFromFirestore(): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = runCatching { requireUid() }.getOrElse { return@withContext Result.failure(it) }
        _syncStatus.value = SyncStatus.Downloading(ALL_COLLECTIONS_IDENTIFIER, 0f)

        return@withContext try {
            listenerManager.stopAll()
            safeInsert.clearCaches()

            downloadManager.safeRestore(uid, buildRestoreConfigs(), _syncStatus).getOrThrow()

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Cloud restoration pipeline broken down")
            _syncStatus.value = SyncStatus.Error(SyncErrorInfo(message = e.message ?: "Restore failed", cause = e))
            Result.failure(e)
        }
    }

    override suspend fun initialSync(): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = runCatching { requireUid() }.getOrElse { return@withContext Result.failure(it) }
        _syncStatus.value = SyncStatus.Downloading(ALL_COLLECTIONS_IDENTIFIER, 0f)

        return@withContext try {
            val configs = buildDownloadConfigs()
            configs.forEach { config ->
                downloadManager.downloadFull(uid, config, _syncStatus)
            }

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Initial down-link replication flow broken down")
            _syncStatus.value = SyncStatus.Error(SyncErrorInfo(message = e.message ?: "Initial sync failed", cause = e))
            Result.failure(e)
        }
    }

    override fun startRealtimeSync() {
        val uid = firebaseAuth.currentUser?.uid ?: return
        if (listenerManager.isActive && listenerManager.activeSessionUid == uid) return

        val activeScope = obtainThreadSafeScope()
        activeScope.launch {
            try {
                val configs = buildDownloadConfigs()
                val criticalConfigs = configs.filter {
                    it.collection in setOf(FirestoreConstants.WALLETS, FirestoreConstants.NETWORK_ENTITIES)
                }
                criticalConfigs.forEach { downloadManager.downloadFull(uid, it, _syncStatus) }
            } catch (e: Exception) {
                Timber.e(e, "Dashboard critical core sync initialization failed")
            }

            if (firebaseAuth.currentUser?.uid == uid) {
                listenerManager.startListeners(uid, activeScope, buildListenerConfigs())
            }
        }
    }

    override fun stopRealtimeSync() {
        listenerManager.stopAll()
    }

    override suspend fun deleteAllUserData(): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = runCatching { requireUid() }.getOrElse { return@withContext Result.failure(it) }
        return@withContext try {
            listenerManager.stopAll()

            val userDoc = firestore.collection(FirestoreConstants.USERS_COLLECTION).document(uid)
            val processingCollectionsList = ALL_COLLECTIONS + FirestoreConstants.METADATA

            processingCollectionsList.forEach { collectionName ->
                val documentsSnapshot = userDoc.collection(collectionName).get().await()
                documentsSnapshot.documents.chunked(FIRESTORE_MAX_BATCH_SIZE).forEach { chunk ->
                    val writeBatch = firestore.batch()
                    chunk.forEach { writeBatch.delete(it.reference) }
                    writeBatch.commit().await()
                }
            }

            userDoc.delete().await()

            safeInsert.clearCaches()

            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to purge user transactional footprint from Firestore")
            Result.failure(e)
        }
    }

    fun destroy() {
        listenerManager.stopAll()
        safeInsert.clearCaches()
        activeCoroutineScope.getAndSet(null)?.also { targetScope ->
            targetScope.cancel()
        }
    }

    // --- Configuration builders ---

    private suspend fun buildUploadBatches(): List<UploadBatch> = listOf(
        UploadBatch(FirestoreConstants.WALLETS, database.walletDao().getAllWallets().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.NETWORK_ENTITIES, database.networkDao().getAllEntities().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.WORK_LOGS, database.workLogDao().getAllWorkLogs().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.TRANSACTIONS, database.transactionDao().getAllTransactions().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.DUES, database.dueDao().getAllDuesWithPayments().first().map { it.due.id.toString() to it.due.toMap() }),
        UploadBatch(FirestoreConstants.DUE_ITEMS, database.dueDao().getAllDuesWithPayments().first().flatMap { dueWP ->
            database.dueDao().getItemsForDue(dueWP.due.id).first().map { it.id.toString() to it.toMap() }
        }),
        UploadBatch(FirestoreConstants.DUE_PAYMENTS, database.dueDao().getAllDuesWithPayments().first().flatMap { dueWP ->
            dueWP.payments.map { it.id.toString() to it.toMap() }
        }),
        UploadBatch(FirestoreConstants.TIMELINE, database.timelineDao().getAllTimelineEntries().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.GOALS, database.goalDao().getAllGoals().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.ITEMS, database.itemDao().getAllItems().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.NOTIFICATIONS, database.notificationDao().getAllNotifications().first().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.ANALYTICS, database.analyticsDao().getAllAnalytics().first().map { it.key to it.toMap() }),
        UploadBatch(FirestoreConstants.WORKFLOW_TEMPLATES, database.workflowDao().getAllTemplateEntitiesSync().map { it.id.toString() to it.toMap() }),
        UploadBatch(FirestoreConstants.WORKFLOW_STEPS, database.workflowDao().getAllTemplateEntitiesSync().flatMap { t ->
            database.workflowDao().getStepsForTemplateSync(t.id).map { it.id.toString() to it.toMap() }
        }),
        UploadBatch(FirestoreConstants.WORK_LOG_STEPS, database.workLogDao().getAllWorkLogs().first().flatMap { wl ->
            database.workLogStepDao().getStepsForWorkLog(wl.id).first().map { it.id.toString() to it.toMap() }
        })
    )

    private fun buildDownloadConfigs(): List<DownloadConfig<Any>> = listOf(
        downloadConfig(FirestoreConstants.WALLETS, { it.toWalletEntity() }, { database.walletDao().upsertIfNewer(it as WalletEntity) }),
        downloadConfig(FirestoreConstants.NETWORK_ENTITIES, { it.toNetworkEntity() }, { database.networkDao().upsertIfNewer(it as NetworkEntity) }),
        downloadConfig(FirestoreConstants.WORKFLOW_TEMPLATES, { it.toWorkflowTemplateEntity() }, { database.workflowDao().insertTemplate(it as WorkflowTemplateEntity) }),
        downloadConfig(FirestoreConstants.WORK_LOGS, { it.toWorkLogEntity() }, { safeInsert.insertWorkLog(it as WorkLogEntity) }, dependsOn = listOf(FirestoreConstants.NETWORK_ENTITIES)),
        downloadConfig(FirestoreConstants.TRANSACTIONS, { it.toTransactionEntity() }, { safeInsert.insertTransaction(it as TransactionEntity) }, dependsOn = listOf(FirestoreConstants.WALLETS, FirestoreConstants.NETWORK_ENTITIES)),
        downloadConfig(FirestoreConstants.DUES, { it.toDueEntity() }, { safeInsert.insertDue(it as DueEntity) }, dependsOn = listOf(FirestoreConstants.NETWORK_ENTITIES)),
        downloadConfig(FirestoreConstants.DUE_ITEMS, { it.toDueItemEntity() }, { safeInsert.insertDueItem(it as DueItemEntity) }, dependsOn = listOf(FirestoreConstants.DUES)),
        downloadConfig(FirestoreConstants.DUE_PAYMENTS, { it.toDuePaymentEntity() }, { safeInsert.insertDuePayment(it as DuePaymentEntity) }, dependsOn = listOf(FirestoreConstants.DUES, FirestoreConstants.WALLETS)),
        downloadConfig(FirestoreConstants.WORKFLOW_STEPS, { it.toWorkflowStepEntity() }, { safeInsert.insertWorkflowStep(it as WorkflowStepEntity) }, dependsOn = listOf(FirestoreConstants.WORKFLOW_TEMPLATES)),
        downloadConfig(FirestoreConstants.WORK_LOG_STEPS, { it.toWorkLogStepEntity() }, { safeInsert.insertWorkLogStep(it as WorkLogStepEntity) }, dependsOn = listOf(FirestoreConstants.WORK_LOGS)),
        downloadConfig(FirestoreConstants.TIMELINE, { it.toTimelineEntity() }, { database.timelineDao().insertTimelineEntry(it as TimelineEntity) }),
        downloadConfig(FirestoreConstants.GOALS, { it.toGoalEntity() }, { database.goalDao().upsertIfNewer(it as GoalEntity) }),
        downloadConfig(FirestoreConstants.ITEMS, { it.toItemEntity() }, { database.itemDao().insertItem(it as ItemEntity) }),
        downloadConfig(FirestoreConstants.NOTIFICATIONS, { it.toNotificationEntity() }, { database.notificationDao().insertNotification(it as NotificationEntity) }),
        downloadConfig(FirestoreConstants.ANALYTICS, { it.toAnalyticsEntity() }, { database.analyticsDao().insertAnalytics(it as AnalyticsEntity) })
    )

    private fun buildRestoreConfigs(): List<DownloadConfig<Any>> = buildDownloadConfigs()

    @Suppress("UNCHECKED_CAST")
    private fun <T> downloadConfig(
        collection: String,
        mapper: (DocumentSnapshot) -> T,
        insert: suspend (Any) -> Unit,
        dependsOn: List<String> = emptyList()
    ): DownloadConfig<Any> = DownloadConfig(
        collection = collection,
        mapper = mapper as (DocumentSnapshot) -> Any,
        insert = insert,
        dependsOn = dependsOn
    )

    private fun buildListenerConfigs(): List<CollectionListener<Any>> = listOf(
        listenerConfig(FirestoreConstants.WALLETS, { it.toWalletEntity() }, { database.walletDao().upsertIfNewer(it as WalletEntity) }),
        listenerConfig(FirestoreConstants.NETWORK_ENTITIES, { it.toNetworkEntity() }, { database.networkDao().upsertIfNewer(it as NetworkEntity) }),
        listenerConfig(FirestoreConstants.TRANSACTIONS, { it.toTransactionEntity() }, { safeInsert.insertTransaction(it as TransactionEntity) }),
        listenerConfig(FirestoreConstants.WORK_LOGS, { it.toWorkLogEntity() }, { safeInsert.insertWorkLog(it as WorkLogEntity) }),
        listenerConfig(FirestoreConstants.DUES, { it.toDueEntity() }, { safeInsert.insertDue(it as DueEntity) }),
        listenerConfig(FirestoreConstants.DUE_ITEMS, { it.toDueItemEntity() }, { safeInsert.insertDueItem(it as DueItemEntity) }),
        listenerConfig(FirestoreConstants.DUE_PAYMENTS, { it.toDuePaymentEntity() }, { safeInsert.insertDuePayment(it as DuePaymentEntity) }),
        listenerConfig(FirestoreConstants.TIMELINE, { it.toTimelineEntity() }, { database.timelineDao().insertTimelineEntry(it as TimelineEntity) }),
        listenerConfig(FirestoreConstants.GOALS, { it.toGoalEntity() }, { database.goalDao().upsertIfNewer(it as GoalEntity) }),
        listenerConfig(FirestoreConstants.ITEMS, { it.toItemEntity() }, { database.itemDao().insertItem(it as ItemEntity) }),
        listenerConfig(FirestoreConstants.NOTIFICATIONS, { it.toNotificationEntity() }, { database.notificationDao().insertNotification(it as NotificationEntity) }),
        listenerConfig(FirestoreConstants.ANALYTICS, { it.toAnalyticsEntity() }, { database.analyticsDao().insertAnalytics(it as AnalyticsEntity) })
    )

    @Suppress("UNCHECKED_CAST")
    private fun <T> listenerConfig(
        collection: String,
        mapper: (DocumentSnapshot) -> T,
        onUpsert: suspend (Any) -> Unit
    ): CollectionListener<Any> = CollectionListener(
        collection = collection,
        mapper = mapper as (DocumentSnapshot) -> Any,
        onUpsert = onUpsert
    )

    private suspend fun updateSyncMetadata(uid: String) {
        firestore.collection(FirestoreConstants.USERS_COLLECTION)
            .document(uid)
            .collection(FirestoreConstants.METADATA)
            .document(FirestoreConstants.SYNC_INFO_DOC)
            .set(
                mapOf(
                    "lastBackupTimestamp" to System.currentTimeMillis(),
                    "appVersion" to CLOUD_METADATA_VERSION_STRING
                ),
                SetOptions.merge()
            ).await()
    }

    companion object {
        private const val ALL_COLLECTIONS_IDENTIFIER = "all"
        private const val CLOUD_METADATA_VERSION_STRING = "1.0"

        private const val FIRESTORE_MAX_BATCH_SIZE = 500
        private const val MAX_DB_RETRY_ATTEMPTS = 3
        private const val BASE_RETRY_DELAY_MS = 500L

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