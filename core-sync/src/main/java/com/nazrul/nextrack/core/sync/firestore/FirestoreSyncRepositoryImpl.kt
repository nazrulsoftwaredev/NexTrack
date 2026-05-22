package com.nazrul.nextrack.core.sync.firestore

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.entity.*
import com.nazrul.nextrack.core.domain.repository.FirestoreSyncRepository
import com.nazrul.nextrack.core.domain.repository.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.util.concurrent.ConcurrentLinkedQueue
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreSyncRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
    private val database: AppDatabase
) : FirestoreSyncRepository {

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    override val syncStatus: Flow<SyncStatus> = _syncStatus.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val listeners = mutableListOf<ListenerRegistration>()

    // Pending queue for entities that failed due to FK constraints
    private class PendingInsert(val action: suspend () -> Unit, var retries: Int = 0)
    private val pendingInserts = ConcurrentLinkedQueue<PendingInsert>()
    private val retryMutex = Mutex()
    private var retryJobActive = false

    private fun userCollection(collection: String) =
        firestore.collection(FirestoreConstants.USERS_COLLECTION)
            .document(firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Not authenticated"))
            .collection(collection)

    private fun schedulePendingRetry() {
        scope.launch {
            retryMutex.withLock {
                if (retryJobActive) return@launch
                retryJobActive = true
            }
            // Wait for parent entities to be inserted
            delay(2000)
            repeat(3) { attempt ->
                if (pendingInserts.isEmpty()) {
                    retryMutex.withLock { retryJobActive = false }
                    return@launch
                }
                val batch = mutableListOf<PendingInsert>()
                while (pendingInserts.isNotEmpty()) {
                    pendingInserts.poll()?.let { batch.add(it) }
                }
                val stillPending = mutableListOf<PendingInsert>()
                for (item in batch) {
                    try {
                        item.action()
                    } catch (_: Exception) {
                        if (item.retries < 2) {
                            item.retries++
                            stillPending.add(item)
                        } else {
                            Timber.w("Dropping insert after max retries")
                        }
                    }
                }
                pendingInserts.addAll(stillPending)
                if (pendingInserts.isNotEmpty() && attempt < 2) delay(2000)
            }
            retryMutex.withLock { retryJobActive = false }
        }
    }

    // --- Real-time listeners ---

    override fun startRealtimeSync() {
        stopRealtimeSync()
        val uid = firebaseAuth.currentUser?.uid ?: return

        scope.launch {
            try {
                downloadAllInOrder()
            } catch (e: Exception) {
                Timber.e(e, "Initial ordered download failed, listeners will handle data")
            }
            if (firebaseAuth.currentUser?.uid == uid) {
                try { startListeners() } catch (e: Exception) { Timber.e(e, "Failed to start listeners") }
            }
        }

        Timber.d("Real-time sync started for user $uid")
    }

    private fun startListeners() {
        listeners += userCollection(FirestoreConstants.WALLETS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    val doc = change.document
                    when (change.type) {
                        com.google.firebase.firestore.DocumentChange.Type.ADDED,
                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                            try { database.walletDao().insertWallet(doc.toWalletEntity()) }
                            catch (_: Exception) {}
                        }
                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {}
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.NETWORK_ENTITIES).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    val doc = change.document
                    when (change.type) {
                        com.google.firebase.firestore.DocumentChange.Type.ADDED,
                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                            try { database.networkDao().insertEntity(doc.toNetworkEntity()) }
                            catch (_: Exception) {}
                        }
                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {}
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.TRANSACTIONS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    val doc = change.document
                    when (change.type) {
                        com.google.firebase.firestore.DocumentChange.Type.ADDED,
                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                            val entity = doc.toTransactionEntity()
                            try { database.transactionDao().insertTransaction(entity) }
                            catch (_: Exception) {
                                pendingInserts.add(PendingInsert(action = { database.transactionDao().insertTransaction(entity) }))
                            }
                        }
                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {}
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.WORK_LOGS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    val doc = change.document
                    when (change.type) {
                        com.google.firebase.firestore.DocumentChange.Type.ADDED,
                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                            val entity = doc.toWorkLogEntity()
                            try { database.workLogDao().upsertIfNewer(entity) }
                            catch (_: Exception) {
                                pendingInserts.add(PendingInsert(action = { database.workLogDao().upsertIfNewer(entity) }))
                            }
                        }
                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {}
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.DUES).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    val doc = change.document
                    when (change.type) {
                        com.google.firebase.firestore.DocumentChange.Type.ADDED,
                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                            val entity = doc.toDueEntity()
                            try { database.dueDao().insertDue(entity) }
                            catch (_: Exception) {
                                pendingInserts.add(PendingInsert(action = { database.dueDao().insertDue(entity) }))
                            }
                        }
                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {}
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.DUE_ITEMS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    val doc = change.document
                    when (change.type) {
                        com.google.firebase.firestore.DocumentChange.Type.ADDED,
                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                            val entity = doc.toDueItemEntity()
                            try { database.dueDao().insertDueItem(entity) }
                            catch (_: Exception) {
                                pendingInserts.add(PendingInsert(action = { database.dueDao().insertDueItem(entity) }))
                            }
                        }
                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {}
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.DUE_PAYMENTS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    val doc = change.document
                    when (change.type) {
                        com.google.firebase.firestore.DocumentChange.Type.ADDED,
                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                            val entity = doc.toDuePaymentEntity()
                            try { database.dueDao().insertDuePayment(entity) }
                            catch (_: Exception) {
                                pendingInserts.add(PendingInsert(action = { database.dueDao().insertDuePayment(entity) }))
                            }
                        }
                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {}
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.TIMELINE).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    if (change.type != com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                        try { database.timelineDao().insertTimelineEntry(change.document.toTimelineEntity()) }
                        catch (_: Exception) {}
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.GOALS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    if (change.type != com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                        try { database.goalDao().insertGoal(change.document.toGoalEntity()) }
                        catch (_: Exception) {}
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.ITEMS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    if (change.type != com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                        try { database.itemDao().insertItem(change.document.toItemEntity()) }
                        catch (_: Exception) {}
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.NOTIFICATIONS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    if (change.type != com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                        try { database.notificationDao().insertNotification(change.document.toNotificationEntity()) }
                        catch (_: Exception) {}
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.ANALYTICS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documentChanges.forEach { change ->
                    if (change.type != com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                        try { database.analyticsDao().insertAnalytics(change.document.toAnalyticsEntity()) }
                        catch (_: Exception) {}
                    }
                }
            }
        }
    }

    override fun stopRealtimeSync() {
        listeners.forEach { it.remove() }
        listeners.clear()
        Timber.d("Real-time sync stopped")
    }

    override suspend fun backupToFirestore(): Result<Unit> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))

        _syncStatus.value = SyncStatus.Syncing
        return try {
            uploadWallets()
            uploadNetworkEntities()
            uploadWorkLogs()
            uploadTransactions()
            uploadDues()
            uploadDueItems()
            uploadDuePayments()
            uploadTimeline()
            uploadGoals()
            uploadItems()
            uploadNotifications()
            uploadAnalytics()
            uploadWorkflowTemplates()
            uploadWorkflowSteps()
            uploadWorkLogSteps()
            updateSyncMetadata(uid)

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Backup to Firestore failed")
            _syncStatus.value = SyncStatus.Error(e.message ?: "Backup failed")
            Result.failure(e)
        }
    }

    override suspend fun restoreFromFirestore(): Result<Unit> {
        firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))

        _syncStatus.value = SyncStatus.Syncing
        return try {
            database.clearAllTables()
            downloadAllInOrder()

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Restore from Firestore failed")
            _syncStatus.value = SyncStatus.Error(e.message ?: "Restore failed")
            Result.failure(e)
        }
    }

    override suspend fun initialSync(): Result<Unit> {
        firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))

        _syncStatus.value = SyncStatus.Syncing
        return try {
            downloadAllInOrder()

            val now = System.currentTimeMillis()
            _syncStatus.value = SyncStatus.Success(now)
            Timber.d("Initial sync completed")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Initial sync failed")
            _syncStatus.value = SyncStatus.Error(e.message ?: "Initial sync failed")
            Result.failure(e)
        }
    }

    override suspend fun deleteAllUserData(): Result<Unit> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val userDoc = firestore.collection(FirestoreConstants.USERS_COLLECTION).document(uid)
            val collections = listOf(
                FirestoreConstants.WALLETS, FirestoreConstants.TRANSACTIONS,
                FirestoreConstants.NETWORK_ENTITIES, FirestoreConstants.WORK_LOGS,
                FirestoreConstants.DUES, FirestoreConstants.DUE_ITEMS,
                FirestoreConstants.DUE_PAYMENTS, FirestoreConstants.TIMELINE,
                FirestoreConstants.GOALS, FirestoreConstants.ITEMS,
                FirestoreConstants.NOTIFICATIONS, FirestoreConstants.ANALYTICS,
                FirestoreConstants.WORKFLOW_TEMPLATES, FirestoreConstants.WORKFLOW_STEPS,
                FirestoreConstants.WORK_LOG_STEPS, FirestoreConstants.METADATA
            )

            coroutineScope {
                collections.map { col ->
                    async {
                        deleteCollection(userDoc.collection(col))
                    }
                }.awaitAll()
            }

            userDoc.delete().await()
            Timber.d("All Firestore user data deleted for $uid")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to delete Firestore user data")
            Result.failure(e)
        }
    }

    private suspend fun downloadAllInOrder() {
        val uid = firebaseAuth.currentUser?.uid ?: return
        fun isStillAuthenticated() = firebaseAuth.currentUser?.uid == uid
        
        // Ensure default wallet exists first so transactions referencing it can be inserted
        ensureDefaultWallet()

        safeDownload("wallets") { downloadWallets() }
        if (!isStillAuthenticated()) return
        safeDownload("network_entities") { downloadNetworkEntities() }
        if (!isStillAuthenticated()) return
        safeDownload("workflow_templates") { downloadWorkflowTemplates() }
        safeDownload("workflow_steps") { downloadWorkflowSteps() }
        safeDownload("work_logs") { downloadWorkLogs() }
        safeDownload("work_log_steps") { downloadWorkLogSteps() }
        if (!isStillAuthenticated()) return
        safeDownload("dues") { downloadDues() }
        safeDownload("transactions") { downloadTransactions() }
        safeDownload("due_items") { downloadDueItems() }
        safeDownload("due_payments") { downloadDuePayments() }
        safeDownload("timeline") { downloadTimeline() }
        safeDownload("goals") { downloadGoals() }
        safeDownload("items") { downloadItems() }
        safeDownload("notifications") { downloadNotifications() }
        safeDownload("analytics") { downloadAnalytics() }
        
        // Final retry for anything that failed due to FK constraints during bulk download
        if (pendingInserts.isNotEmpty()) schedulePendingRetry()
    }

    private suspend fun ensureDefaultWallet() {
        val wallets = database.walletDao().getAllWallets().first()
        if (wallets.none { it.type.equals("Physical", ignoreCase = true) }) {
            database.walletDao().insertWallet(
                WalletEntity(name = "Cash", type = "Physical", isDefault = true, isRemovable = false)
            )
            Timber.d("Created default Cash wallet")
        }
    }

    private suspend fun safeDownload(name: String, block: suspend () -> Unit) {
        try {
            block()
            Timber.d("Downloaded $name successfully")
        } catch (e: Exception) {
            Timber.e(e, "Failed to download $name")
        }
    }

    // --- Upload methods (safe batch-merge, no destructive delete) ---

    private suspend fun batchUpload(
        collectionName: String,
        documents: List<Pair<String, Map<String, Any?>>>
    ) {
        if (documents.isEmpty()) return
        val col = userCollection(collectionName)
        documents.chunked(450).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { (docId, data) ->
                batch.set(col.document(docId), data, SetOptions.merge())
            }
            batch.commit().await()
        }
    }

    private suspend fun uploadWallets() {
        val items = database.walletDao().getAllWallets().first()
        batchUpload(FirestoreConstants.WALLETS, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadNetworkEntities() {
        val items = database.networkDao().getAllEntities().first()
        batchUpload(FirestoreConstants.NETWORK_ENTITIES, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadWorkLogs() {
        val items = database.workLogDao().getAllWorkLogs().first()
        batchUpload(FirestoreConstants.WORK_LOGS, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadTransactions() {
        val items = database.transactionDao().getAllTransactions().first()
        batchUpload(FirestoreConstants.TRANSACTIONS, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadDues() {
        val items = database.dueDao().getAllDuesWithPayments().first()
        batchUpload(FirestoreConstants.DUES, items.map { it.due.id.toString() to it.due.toMap() })
    }

    private suspend fun uploadDueItems() {
        val dues = database.dueDao().getAllDuesWithPayments().first()
        val allItems = mutableListOf<Pair<String, Map<String, Any?>>>()
        dues.forEach { dueWithPayments ->
            val items = database.dueDao().getItemsForDue(dueWithPayments.due.id).first()
            items.forEach { item -> allItems.add(item.id.toString() to item.toMap()) }
        }
        batchUpload(FirestoreConstants.DUE_ITEMS, allItems)
    }

    private suspend fun uploadDuePayments() {
        val dues = database.dueDao().getAllDuesWithPayments().first()
        val allPayments = mutableListOf<Pair<String, Map<String, Any?>>>()
        dues.forEach { dueWithPayments ->
            dueWithPayments.payments.forEach { payment ->
                allPayments.add(payment.id.toString() to payment.toMap())
            }
        }
        batchUpload(FirestoreConstants.DUE_PAYMENTS, allPayments)
    }

    private suspend fun uploadTimeline() {
        val items = database.timelineDao().getAllTimelineEntries().first()
        batchUpload(FirestoreConstants.TIMELINE, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadGoals() {
        val items = database.goalDao().getAllGoals().first()
        batchUpload(FirestoreConstants.GOALS, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadItems() {
        val items = database.itemDao().getAllItems().first()
        batchUpload(FirestoreConstants.ITEMS, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadNotifications() {
        val items = database.notificationDao().getAllNotifications().first()
        batchUpload(FirestoreConstants.NOTIFICATIONS, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadAnalytics() {
        val items = database.analyticsDao().getAllAnalytics().first()
        batchUpload(FirestoreConstants.ANALYTICS, items.map { it.key to it.toMap() })
    }

    private suspend fun uploadWorkflowTemplates() {
        val items = database.workflowDao().getAllTemplateEntitiesSync()
        batchUpload(FirestoreConstants.WORKFLOW_TEMPLATES, items.map { it.id.toString() to it.toMap() })
    }

    private suspend fun uploadWorkflowSteps() {
        val templates = database.workflowDao().getAllTemplateEntitiesSync()
        val allSteps = mutableListOf<Pair<String, Map<String, Any?>>>()
        templates.forEach { template ->
            val steps = database.workflowDao().getStepsForTemplateSync(template.id)
            steps.forEach { step -> allSteps.add(step.id.toString() to step.toMap()) }
        }
        batchUpload(FirestoreConstants.WORKFLOW_STEPS, allSteps)
    }

    private suspend fun uploadWorkLogSteps() {
        val workLogs = database.workLogDao().getAllWorkLogs().first()
        val allSteps = mutableListOf<Pair<String, Map<String, Any?>>>()
        workLogs.forEach { workLog ->
            val steps = database.workLogStepDao().getStepsForWorkLog(workLog.id).first()
            steps.forEach { step -> allSteps.add(step.id.toString() to step.toMap()) }
        }
        batchUpload(FirestoreConstants.WORK_LOG_STEPS, allSteps)
    }

    // --- Download methods ---

    private suspend fun downloadWallets() {
        val docs = userCollection(FirestoreConstants.WALLETS).get().await()
        Timber.d("Firestore wallets: ${docs.size()} documents")
        docs.forEach { doc ->
            try { database.walletDao().insertWallet(doc.toWalletEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert wallet ${doc.id}") }
        }
    }

    private suspend fun downloadNetworkEntities() {
        val docs = userCollection(FirestoreConstants.NETWORK_ENTITIES).get().await()
        Timber.d("Firestore network_entities: ${docs.size()} documents")
        docs.forEach { doc ->
            try { database.networkDao().insertEntity(doc.toNetworkEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert network entity ${doc.id}") }
        }
    }

    private suspend fun downloadWorkLogs() {
        val docs = userCollection(FirestoreConstants.WORK_LOGS).get().await()
        Timber.d("Firestore work_logs: ${docs.size()} documents")
        docs.forEach { doc ->
            val entity = doc.toWorkLogEntity()
            try { database.workLogDao().upsertIfNewer(entity) }
            catch (e: Exception) {
                Timber.w(e, "Failed to insert work log ${doc.id}, adding to pending")
                pendingInserts.add(PendingInsert(action = { database.workLogDao().upsertIfNewer(entity) }))
            }
        }
    }

    private suspend fun downloadTransactions() {
        val docs = userCollection(FirestoreConstants.TRANSACTIONS).get().await()
        Timber.d("Firestore transactions: ${docs.size()} documents")
        docs.forEach { doc ->
            val entity = doc.toTransactionEntity()
            try { database.transactionDao().insertTransaction(entity) }
            catch (e: Exception) {
                Timber.w(e, "Failed to insert transaction ${doc.id}, adding to pending")
                pendingInserts.add(PendingInsert(action = { database.transactionDao().insertTransaction(entity) }))
            }
        }
    }

    private suspend fun downloadDues() {
        val docs = userCollection(FirestoreConstants.DUES).get().await()
        Timber.d("Firestore dues: ${docs.size()} documents")
        docs.forEach { doc ->
            val entity = doc.toDueEntity()
            try { database.dueDao().insertDue(entity) }
            catch (e: Exception) {
                Timber.w(e, "Failed to insert due ${doc.id}, adding to pending")
                pendingInserts.add(PendingInsert(action = { database.dueDao().insertDue(entity) }))
            }
        }
    }

    private suspend fun downloadDueItems() {
        val docs = userCollection(FirestoreConstants.DUE_ITEMS).get().await()
        Timber.d("Firestore due_items: ${docs.size()} documents")
        docs.forEach { doc ->
            val entity = doc.toDueItemEntity()
            try { database.dueDao().insertDueItem(entity) }
            catch (e: Exception) {
                Timber.w(e, "Failed to insert due item ${doc.id}, adding to pending")
                pendingInserts.add(PendingInsert(action = { database.dueDao().insertDueItem(entity) }))
            }
        }
    }

    private suspend fun downloadDuePayments() {
        val docs = userCollection(FirestoreConstants.DUE_PAYMENTS).get().await()
        Timber.d("Firestore due_payments: ${docs.size()} documents")
        docs.forEach { doc ->
            val entity = doc.toDuePaymentEntity()
            try { database.dueDao().insertDuePayment(entity) }
            catch (e: Exception) {
                Timber.w(e, "Failed to insert due payment ${doc.id}, adding to pending")
                pendingInserts.add(PendingInsert(action = { database.dueDao().insertDuePayment(entity) }))
            }
        }
    }

    private suspend fun downloadTimeline() {
        val docs = userCollection(FirestoreConstants.TIMELINE).get().await()
        docs.forEach { doc ->
            database.timelineDao().insertTimelineEntry(doc.toTimelineEntity())
        }
    }

    private suspend fun downloadGoals() {
        val docs = userCollection(FirestoreConstants.GOALS).get().await()
        docs.forEach { doc ->
            database.goalDao().insertGoal(doc.toGoalEntity())
        }
    }

    private suspend fun downloadItems() {
        val docs = userCollection(FirestoreConstants.ITEMS).get().await()
        Timber.d("Firestore items: ${docs.size()} documents")
        docs.forEach { doc ->
            try { database.itemDao().insertItem(doc.toItemEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert item ${doc.id}") }
        }
    }

    private suspend fun downloadNotifications() {
        val docs = userCollection(FirestoreConstants.NOTIFICATIONS).get().await()
        docs.forEach { doc ->
            database.notificationDao().insertNotification(doc.toNotificationEntity())
        }
    }

    private suspend fun downloadAnalytics() {
        val docs = userCollection(FirestoreConstants.ANALYTICS).get().await()
        docs.forEach { doc ->
            database.analyticsDao().insertAnalytics(doc.toAnalyticsEntity())
        }
    }

    private suspend fun downloadWorkflowTemplates() {
        val docs = userCollection(FirestoreConstants.WORKFLOW_TEMPLATES).get().await()
        Timber.d("Firestore workflow_templates: ${docs.size()} documents")
        docs.forEach { doc ->
            try {
                val entity = doc.toWorkflowTemplateEntity()
                // Check if template with same category exists locally to avoid cascade delete
                val existing = database.workflowDao().getTemplateEntityByCategory(entity.category)
                if (existing == null) {
                    database.workflowDao().insertTemplate(entity)
                }
                // If exists, keep local version to preserve step relationships
            }
            catch (e: Exception) { Timber.w(e, "Failed to insert workflow template ${doc.id}") }
        }
    }

    private suspend fun downloadWorkflowSteps() {
        val docs = userCollection(FirestoreConstants.WORKFLOW_STEPS).get().await()
        Timber.d("Firestore workflow_steps: ${docs.size()} documents")
        // Build a map of Firestore templateId -> local templateId
        val localTemplates = database.workflowDao().getAllTemplateEntitiesSync()
        val templateDocs = userCollection(FirestoreConstants.WORKFLOW_TEMPLATES).get().await()
        val firestoreIdToCategory = templateDocs.associate { 
            (it.getLong("id") ?: it.get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L) to (it.getString("category") ?: "")
        }
        val categoryToLocalId = localTemplates.associate { it.category to it.id }

        docs.forEach { doc ->
            try {
                val entity = doc.toWorkflowStepEntity()
                val category = firestoreIdToCategory[entity.templateId]
                val localTemplateId = category?.let { categoryToLocalId[it] } ?: entity.templateId
                val finalEntity = entity.copy(templateId = localTemplateId)
                try { database.workflowDao().insertSteps(listOf(finalEntity)) }
                catch (e: Exception) {
                    Timber.w(e, "Failed to insert workflow step ${doc.id}, adding to pending")
                    pendingInserts.add(PendingInsert(action = { database.workflowDao().insertSteps(listOf(finalEntity)) }))
                }
            }
            catch (e: Exception) { Timber.w(e, "Failed to insert workflow step ${doc.id}") }
        }
    }

    private suspend fun downloadWorkLogSteps() {
        val docs = userCollection(FirestoreConstants.WORK_LOG_STEPS).get().await()
        Timber.d("Firestore work_log_steps: ${docs.size()} documents")
        docs.forEach { doc ->
            try {
                // Skip batch documents (contain nested arrays, not a single step)
                if (doc.id.contains("batch")) {
                    doc.reference.delete()
                    return@forEach
                }
                val entity = doc.toWorkLogStepEntity()
                // Skip ghost steps with empty title
                if (entity.title.isBlank()) {
                    doc.reference.delete()
                    return@forEach
                }
                try { database.workLogStepDao().insertStep(entity) }
                catch (e: Exception) {
                    Timber.w(e, "Failed to insert work log step ${doc.id}, adding to pending")
                    pendingInserts.add(PendingInsert(action = { database.workLogStepDao().insertStep(entity) }))
                }
            }
            catch (e: Exception) { Timber.w(e, "Failed to insert work log step ${doc.id}") }
        }
    }

    // --- Helpers ---

    private suspend fun deleteCollection(col: com.google.firebase.firestore.CollectionReference) {
        val docs = col.get().await()
        if (docs.isEmpty) return
        
        docs.documents.chunked(500).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    private suspend fun updateSyncMetadata(uid: String) {
        firestore.collection(FirestoreConstants.USERS_COLLECTION)
            .document(uid)
            .collection(FirestoreConstants.METADATA)
            .document(FirestoreConstants.SYNC_INFO_DOC)
            .set(
                mapOf(
                    "lastBackupTimestamp" to System.currentTimeMillis(),
                    "appVersion" to "1.0"
                ),
                SetOptions.merge()
            ).await()
    }
}
