package com.nazrul.nextrack.core.sync.orchestrator

import com.google.firebase.auth.FirebaseAuth
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.dao.SyncMetadataDao
import com.nazrul.nextrack.core.database.entity.*
import com.nazrul.nextrack.core.domain.sync.SyncStatus
import com.nazrul.nextrack.core.sync.firestore.FirestoreConstants
import com.nazrul.nextrack.core.sync.firestore.*
import com.nazrul.nextrack.core.sync.manager.DownloadConfig
import com.nazrul.nextrack.core.sync.manager.DownloadManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncOrchestrator @Inject constructor(
    private val downloadManager: DownloadManager,
    private val firebaseAuth: FirebaseAuth,
    private val syncMetadataDao: SyncMetadataDao,
    private val database: AppDatabase
) {
    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private companion object {
        val CACHE_DURATIONS = mapOf(
            FirestoreConstants.WALLETS to 5 * 60_000L,
            FirestoreConstants.TRANSACTIONS to 2 * 60_000L,
            FirestoreConstants.WORK_LOGS to 5 * 60_000L,
            FirestoreConstants.GOALS to 5 * 60_000L,
            FirestoreConstants.TIMELINE to 5 * 60_000L,
            FirestoreConstants.ANALYTICS to 30 * 60_000L,
            FirestoreConstants.NOTIFICATIONS to 30 * 60_000L,
            FirestoreConstants.WORKFLOW_TEMPLATES to 0L,
            FirestoreConstants.WORKFLOW_STEPS to 0L
        )
        const val DEFAULT_CACHE_DURATION = 10 * 60_000L

        // Only collections with 'updatedAt' field in Firestore documents can use incremental sync
        val INCREMENTAL_COLLECTIONS = setOf(
            FirestoreConstants.WORK_LOGS
        )
    }

    suspend fun syncDashboard() = syncCollections(setOf(
        FirestoreConstants.WALLETS, FirestoreConstants.NETWORK_ENTITIES,
        FirestoreConstants.WORK_LOGS, FirestoreConstants.GOALS, FirestoreConstants.TIMELINE
    ))

    suspend fun syncWallets() = syncCollections(setOf(
        FirestoreConstants.WALLETS, FirestoreConstants.TRANSACTIONS
    ))

    suspend fun syncAnalytics() = syncCollections(setOf(
        FirestoreConstants.TRANSACTIONS, FirestoreConstants.WALLETS
    ))

    suspend fun syncDues() = syncCollections(setOf(
        FirestoreConstants.DUES, FirestoreConstants.DUE_ITEMS,
        FirestoreConstants.DUE_PAYMENTS, FirestoreConstants.NETWORK_ENTITIES
    ))

    suspend fun syncWork() = syncCollections(setOf(
        FirestoreConstants.WORK_LOGS, FirestoreConstants.WORK_LOG_STEPS,
        FirestoreConstants.WORKFLOW_TEMPLATES, FirestoreConstants.WORKFLOW_STEPS,
        FirestoreConstants.NETWORK_ENTITIES
    ))

    suspend fun syncNetwork() = syncCollections(setOf(FirestoreConstants.NETWORK_ENTITIES))

    suspend fun syncGoals() = syncCollections(setOf(FirestoreConstants.GOALS))

    suspend fun syncTimeline() = syncCollections(setOf(FirestoreConstants.TIMELINE))

    suspend fun syncTransactions() = syncCollections(setOf(
        FirestoreConstants.TRANSACTIONS, FirestoreConstants.WALLETS
    ))

    suspend fun syncItems() = syncCollections(setOf(FirestoreConstants.ITEMS))

    suspend fun syncCalendar() = syncCollections(setOf(
        FirestoreConstants.WORK_LOGS, FirestoreConstants.NETWORK_ENTITIES
    ))

    suspend fun forceSync(collections: Set<String>) {
        val uid = firebaseAuth.currentUser?.uid ?: return
        val configs = buildConfigs().filter { it.collection in collections }
        configs.forEach { config ->
            awaitOrLaunch(config.collection) {
                if (config.collection in INCREMENTAL_COLLECTIONS) {
                    downloadManager.downloadIncremental(uid, config, _syncStatus)
                } else {
                    downloadManager.downloadFull(uid, config, _syncStatus)
                }
            }
        }
    }

    suspend fun syncCollections(collections: Set<String>) {
        val uid = firebaseAuth.currentUser?.uid ?: return
        val now = System.currentTimeMillis()
        val stale = collections.filter { col ->
            val lastSync = syncMetadataDao.getLastSyncTimestamp(col) ?: 0L
            val duration = CACHE_DURATIONS[col] ?: DEFAULT_CACHE_DURATION
            (now - lastSync) > duration
        }
        if (stale.isEmpty()) return

        val configs = buildConfigs().filter { it.collection in stale }
        configs.forEach { config ->
            awaitOrLaunch(config.collection) {
                if (config.collection in INCREMENTAL_COLLECTIONS) {
                    downloadManager.downloadIncremental(uid, config, _syncStatus)
                } else {
                    downloadManager.downloadFull(uid, config, _syncStatus)
                }
            }
        }
    }

    private suspend fun awaitOrLaunch(collection: String, block: suspend () -> Unit) {
        activeJobs[collection]?.let { job ->
            if (job.isActive) { job.join(); return }
        }
        val job = scope.launch {
            try { block() } catch (e: Exception) {
                Timber.e(e, "SyncOrchestrator: Failed to sync $collection")
            }
        }
        activeJobs[collection] = job
        job.join()
    }

    @Suppress("UNCHECKED_CAST")
    private fun buildConfigs(): List<DownloadConfig<Any>> = listOf(
        DownloadConfig(FirestoreConstants.WALLETS, { it.toWalletEntity() as Any }, { database.walletDao().insertWallet(it as WalletEntity) }),
        DownloadConfig(FirestoreConstants.NETWORK_ENTITIES, { it.toNetworkEntity() as Any }, { database.networkDao().insertEntity(it as NetworkEntity) }),
        DownloadConfig(FirestoreConstants.TRANSACTIONS, { it.toTransactionEntity() as Any }, { database.transactionDao().insertTransaction(it as TransactionEntity) },
            dependsOn = listOf(FirestoreConstants.WALLETS, FirestoreConstants.NETWORK_ENTITIES)),
        DownloadConfig(FirestoreConstants.WORK_LOGS, { it.toWorkLogEntity() as Any }, { database.workLogDao().upsertIfNewer(it as WorkLogEntity) },
            dependsOn = listOf(FirestoreConstants.NETWORK_ENTITIES)),
        DownloadConfig(FirestoreConstants.WORK_LOG_STEPS, { it.toWorkLogStepEntity() as Any }, { database.workLogStepDao().insertStep(it as WorkLogStepEntity) },
            dependsOn = listOf(FirestoreConstants.WORK_LOGS)),
        DownloadConfig(FirestoreConstants.WORKFLOW_TEMPLATES, { doc ->
            // Extract template + embedded steps from the document
            val template = doc.toWorkflowTemplateEntity()
            val steps = (doc.get("steps") as? List<*>)?.mapIndexedNotNull { index, item ->
                val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
                WorkflowStepEntity(
                    templateId = template.id,
                    title = map["title"]?.toString() ?: return@mapIndexedNotNull null,
                    stepOrder = (map["order"] as? Number)?.toInt() ?: index
                )
            } ?: emptyList()
            (template to steps) as Any
        }, { pair ->
            val (template, steps) = @Suppress("UNCHECKED_CAST") (pair as Pair<WorkflowTemplateEntity, List<WorkflowStepEntity>>)
            database.workflowDao().insertTemplateWithSteps(template, steps)
        }),
        DownloadConfig(FirestoreConstants.WORKFLOW_STEPS, { it.toWorkflowStepEntity() as Any }, { database.workflowDao().insertSteps(listOf(it as WorkflowStepEntity)) },
            dependsOn = listOf(FirestoreConstants.WORKFLOW_TEMPLATES)),
        DownloadConfig(FirestoreConstants.DUES, { it.toDueEntity() as Any }, { database.dueDao().insertDue(it as DueEntity) },
            dependsOn = listOf(FirestoreConstants.NETWORK_ENTITIES)),
        DownloadConfig(FirestoreConstants.DUE_ITEMS, { it.toDueItemEntity() as Any }, { entity ->
            try { database.dueDao().insertDueItem(entity as DueItemEntity) } catch (_: Exception) {}
        },
            dependsOn = listOf(FirestoreConstants.DUES)),
        DownloadConfig(FirestoreConstants.DUE_PAYMENTS, { it.toDuePaymentEntity() as Any }, { entity ->
            try { database.dueDao().insertDuePayment(entity as DuePaymentEntity) } catch (_: Exception) {}
        },
            dependsOn = listOf(FirestoreConstants.DUES, FirestoreConstants.WALLETS)),
        DownloadConfig(FirestoreConstants.GOALS, { it.toGoalEntity() as Any }, { database.goalDao().insertGoal(it as GoalEntity) }),
        DownloadConfig(FirestoreConstants.TIMELINE, { it.toTimelineEntity() as Any }, { database.timelineDao().insertTimelineEntry(it as TimelineEntity) }),
        DownloadConfig(FirestoreConstants.NOTIFICATIONS, { it.toNotificationEntity() as Any }, { database.notificationDao().insertNotification(it as NotificationEntity) }),
        DownloadConfig(FirestoreConstants.ANALYTICS, { it.toAnalyticsEntity() as Any }, { database.analyticsDao().insertAnalytics(it as AnalyticsEntity) }),
        DownloadConfig(FirestoreConstants.ITEMS, { it.toItemEntity() as Any }, { database.itemDao().insertItem(it as ItemEntity) })
    )
}
