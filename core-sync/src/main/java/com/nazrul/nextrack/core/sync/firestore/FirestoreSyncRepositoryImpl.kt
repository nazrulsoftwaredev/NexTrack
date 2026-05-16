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

        // First, do an ordered initial load to ensure parent entities exist
        scope.launch {
            try {
                downloadAllInOrder()
            } catch (e: Exception) {
                Timber.e(e, "Initial ordered download failed, listeners will handle data")
            }
            // Start real-time listeners after initial load
            startListeners()
            // After a delay, do a full backup to ensure all local data is in Firestore
            delay(5000)
            try {
                backupToFirestore()
                Timber.d("Post-sync backup completed")
            } catch (e: Exception) {
                Timber.e(e, "Post-sync backup failed")
            }
        }

        Timber.d("Real-time sync started for user $uid")
    }

    private fun startListeners() {
        listeners += userCollection(FirestoreConstants.WALLETS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    try { database.walletDao().insertWallet(doc.toWalletEntity()) }
                    catch (_: Exception) {}
                }
            }
        }

        listeners += userCollection(FirestoreConstants.NETWORK_ENTITIES).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    try { database.networkDao().insertEntity(doc.toNetworkEntity()) }
                    catch (_: Exception) {}
                }
            }
        }

        listeners += userCollection(FirestoreConstants.TRANSACTIONS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    val entity = doc.toTransactionEntity()
                    try { database.transactionDao().insertTransaction(entity) }
                    catch (_: Exception) {
                        pendingInserts.add(PendingInsert(action = { database.transactionDao().insertTransaction(entity) }))
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.WORK_LOGS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    val entity = doc.toWorkLogEntity()
                    try { database.workLogDao().upsertWorkLog(entity) }
                    catch (_: Exception) {
                        pendingInserts.add(PendingInsert(action = { database.workLogDao().upsertWorkLog(entity) }))
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.DUES).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    val entity = doc.toDueEntity()
                    try { database.dueDao().insertDue(entity) }
                    catch (_: Exception) {
                        pendingInserts.add(PendingInsert(action = { database.dueDao().insertDue(entity) }))
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.DUE_ITEMS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    val entity = doc.toDueItemEntity()
                    try { database.dueDao().insertDueItem(entity) }
                    catch (_: Exception) {
                        pendingInserts.add(PendingInsert(action = { database.dueDao().insertDueItem(entity) }))
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.DUE_PAYMENTS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    val entity = doc.toDuePaymentEntity()
                    try { database.dueDao().insertDuePayment(entity) }
                    catch (_: Exception) {
                        pendingInserts.add(PendingInsert(action = { database.dueDao().insertDuePayment(entity) }))
                    }
                }
                if (pendingInserts.isNotEmpty()) schedulePendingRetry()
            }
        }

        listeners += userCollection(FirestoreConstants.TIMELINE).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    try { database.timelineDao().insertTimelineEntry(doc.toTimelineEntity()) }
                    catch (_: Exception) {}
                }
            }
        }

        listeners += userCollection(FirestoreConstants.GOALS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    try { database.goalDao().insertGoal(doc.toGoalEntity()) }
                    catch (_: Exception) {}
                }
            }
        }

        listeners += userCollection(FirestoreConstants.ITEMS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    try { database.itemDao().insertItem(doc.toItemEntity()) }
                    catch (_: Exception) {}
                }
            }
        }

        listeners += userCollection(FirestoreConstants.NOTIFICATIONS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    try { database.notificationDao().insertNotification(doc.toNotificationEntity()) }
                    catch (_: Exception) {}
                }
            }
        }

        listeners += userCollection(FirestoreConstants.ANALYTICS).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener
            scope.launch {
                snapshot.documents.forEach { doc ->
                    try { database.analyticsDao().insertAnalytics(doc.toAnalyticsEntity()) }
                    catch (_: Exception) {}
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
                FirestoreConstants.METADATA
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
        safeDownload("wallets") { downloadWallets() }
        safeDownload("network_entities") { downloadNetworkEntities() }
        safeDownload("work_logs") { downloadWorkLogs() }
        safeDownload("dues") { downloadDues() }
        safeDownload("transactions") { downloadTransactions() }
        safeDownload("due_items") { downloadDueItems() }
        safeDownload("due_payments") { downloadDuePayments() }
        safeDownload("timeline") { downloadTimeline() }
        safeDownload("goals") { downloadGoals() }
        safeDownload("items") { downloadItems() }
        safeDownload("notifications") { downloadNotifications() }
        safeDownload("analytics") { downloadAnalytics() }
    }

    private suspend fun safeDownload(name: String, block: suspend () -> Unit) {
        try {
            block()
            Timber.d("Downloaded $name successfully")
        } catch (e: Exception) {
            Timber.e(e, "Failed to download $name")
        }
    }

    // --- Upload methods ---

    private suspend fun uploadWallets() {
        val items = database.walletDao().getAllWallets().first()
        val col = userCollection(FirestoreConstants.WALLETS)
        // Clear remote first
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadNetworkEntities() {
        val items = database.networkDao().getAllEntities().first()
        val col = userCollection(FirestoreConstants.NETWORK_ENTITIES)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadWorkLogs() {
        val items = database.workLogDao().getAllWorkLogs().first()
        val col = userCollection(FirestoreConstants.WORK_LOGS)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadTransactions() {
        val items = database.transactionDao().getAllTransactions().first()
        val col = userCollection(FirestoreConstants.TRANSACTIONS)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadDues() {
        val items = database.dueDao().getAllDuesWithPayments().first()
        val col = userCollection(FirestoreConstants.DUES)
        deleteCollection(col)
        items.forEach { dueWithPayments ->
            col.document(dueWithPayments.due.id.toString()).set(dueWithPayments.due.toMap()).await()
        }
    }

    private suspend fun uploadDueItems() {
        // Collect all due items across all dues
        val dues = database.dueDao().getAllDuesWithPayments().first()
        val col = userCollection(FirestoreConstants.DUE_ITEMS)
        deleteCollection(col)
        dues.forEach { dueWithPayments ->
            val items = database.dueDao().getItemsForDue(dueWithPayments.due.id).first()
            items.forEach { item ->
                col.document(item.id.toString()).set(item.toMap()).await()
            }
        }
    }

    private suspend fun uploadDuePayments() {
        val dues = database.dueDao().getAllDuesWithPayments().first()
        val col = userCollection(FirestoreConstants.DUE_PAYMENTS)
        deleteCollection(col)
        dues.forEach { dueWithPayments ->
            dueWithPayments.payments.forEach { payment ->
                col.document(payment.id.toString()).set(payment.toMap()).await()
            }
        }
    }

    private suspend fun uploadTimeline() {
        val items = database.timelineDao().getAllTimelineEntries().first()
        val col = userCollection(FirestoreConstants.TIMELINE)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadGoals() {
        val items = database.goalDao().getAllGoals().first()
        val col = userCollection(FirestoreConstants.GOALS)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadItems() {
        val items = database.itemDao().getAllItems().first()
        val col = userCollection(FirestoreConstants.ITEMS)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadNotifications() {
        val items = database.notificationDao().getAllNotifications().first()
        val col = userCollection(FirestoreConstants.NOTIFICATIONS)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.id.toString()).set(entity.toMap()).await()
        }
    }

    private suspend fun uploadAnalytics() {
        val items = database.analyticsDao().getAllAnalytics().first()
        val col = userCollection(FirestoreConstants.ANALYTICS)
        deleteCollection(col)
        items.forEach { entity ->
            col.document(entity.key).set(entity.toMap()).await()
        }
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
            try { database.workLogDao().upsertWorkLog(doc.toWorkLogEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert work log ${doc.id}") }
        }
    }

    private suspend fun downloadTransactions() {
        val docs = userCollection(FirestoreConstants.TRANSACTIONS).get().await()
        Timber.d("Firestore transactions: ${docs.size()} documents")
        docs.forEach { doc ->
            try { database.transactionDao().insertTransaction(doc.toTransactionEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert transaction ${doc.id}") }
        }
    }

    private suspend fun downloadDues() {
        val docs = userCollection(FirestoreConstants.DUES).get().await()
        Timber.d("Firestore dues: ${docs.size()} documents")
        docs.forEach { doc ->
            try { database.dueDao().insertDue(doc.toDueEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert due ${doc.id}") }
        }
    }

    private suspend fun downloadDueItems() {
        val docs = userCollection(FirestoreConstants.DUE_ITEMS).get().await()
        Timber.d("Firestore due_items: ${docs.size()} documents")
        docs.forEach { doc ->
            try { database.dueDao().insertDueItem(doc.toDueItemEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert due item ${doc.id}") }
        }
    }

    private suspend fun downloadDuePayments() {
        val docs = userCollection(FirestoreConstants.DUE_PAYMENTS).get().await()
        Timber.d("Firestore due_payments: ${docs.size()} documents")
        docs.forEach { doc ->
            try { database.dueDao().insertDuePayment(doc.toDuePaymentEntity()) }
            catch (e: Exception) { Timber.w(e, "Failed to insert due payment ${doc.id}") }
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
