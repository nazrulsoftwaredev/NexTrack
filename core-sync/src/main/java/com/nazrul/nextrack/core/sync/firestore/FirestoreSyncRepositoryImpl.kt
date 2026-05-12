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
    private val database: AppDatabase
) : FirestoreSyncRepository {

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    override val syncStatus: Flow<SyncStatus> = _syncStatus.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val listeners = mutableListOf<ListenerRegistration>()

    private fun userCollection(collection: String) =
        firestore.collection(FirestoreConstants.USERS_COLLECTION)
            .document(firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Not authenticated"))
            .collection(collection)

    // --- Real-time listeners ---

    override fun startRealtimeSync() {
        stopRealtimeSync()
        val uid = firebaseAuth.currentUser?.uid ?: return

        listeners += userCollection(FirestoreConstants.WALLETS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.walletDao().insertWallet(change.document.toWalletEntity())
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.NETWORK_ENTITIES).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.networkDao().insertEntity(change.document.toNetworkEntity())
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.TRANSACTIONS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        try { database.transactionDao().insertTransaction(change.document.toTransactionEntity()) }
                        catch (_: Exception) { /* FK parent may not exist yet */ }
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.WORK_LOGS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.workLogDao().insertWorkLog(change.document.toWorkLogEntity())
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.DUES).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.dueDao().insertDue(change.document.toDueEntity())
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.DUE_ITEMS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        try { database.dueDao().insertDueItem(change.document.toDueItemEntity()) }
                        catch (_: Exception) { /* FK parent may not exist yet */ }
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.DUE_PAYMENTS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        try { database.dueDao().insertDuePayment(change.document.toDuePaymentEntity()) }
                        catch (_: Exception) { /* FK parent may not exist yet */ }
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.TIMELINE).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.timelineDao().insertTimelineEntry(change.document.toTimelineEntity())
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.GOALS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.goalDao().insertGoal(change.document.toGoalEntity())
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.NOTIFICATIONS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.notificationDao().insertNotification(change.document.toNotificationEntity())
                    }
                }
            }
        }

        listeners += userCollection(FirestoreConstants.ANALYTICS).let { col ->
            var first = true
            col.addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                if (first) { first = false; return@addSnapshotListener }
                scope.launch {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) return@forEach
                        database.analyticsDao().insertAnalytics(change.document.toAnalyticsEntity())
                    }
                }
            }
        }

        Timber.d("Real-time sync started for user $uid")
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

            downloadWallets()
            downloadNetworkEntities()
            downloadWorkLogs()
            downloadTransactions()
            downloadDues()
            downloadDueItems()
            downloadDuePayments()
            downloadTimeline()
            downloadGoals()
            downloadNotifications()
            downloadAnalytics()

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
            downloadWallets()
            downloadNetworkEntities()
            downloadWorkLogs()
            downloadTransactions()
            downloadDues()
            downloadDueItems()
            downloadDuePayments()
            downloadTimeline()
            downloadGoals()
            downloadNotifications()
            downloadAnalytics()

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
        docs.forEach { doc ->
            database.walletDao().insertWallet(doc.toWalletEntity())
        }
    }

    private suspend fun downloadNetworkEntities() {
        val docs = userCollection(FirestoreConstants.NETWORK_ENTITIES).get().await()
        docs.forEach { doc ->
            database.networkDao().insertEntity(doc.toNetworkEntity())
        }
    }

    private suspend fun downloadWorkLogs() {
        val docs = userCollection(FirestoreConstants.WORK_LOGS).get().await()
        docs.forEach { doc ->
            database.workLogDao().insertWorkLog(doc.toWorkLogEntity())
        }
    }

    private suspend fun downloadTransactions() {
        val docs = userCollection(FirestoreConstants.TRANSACTIONS).get().await()
        docs.forEach { doc ->
            try { database.transactionDao().insertTransaction(doc.toTransactionEntity()) }
            catch (_: Exception) { /* FK parent may not exist */ }
        }
    }

    private suspend fun downloadDues() {
        val docs = userCollection(FirestoreConstants.DUES).get().await()
        docs.forEach { doc ->
            database.dueDao().insertDue(doc.toDueEntity())
        }
    }

    private suspend fun downloadDueItems() {
        val docs = userCollection(FirestoreConstants.DUE_ITEMS).get().await()
        docs.forEach { doc ->
            try { database.dueDao().insertDueItem(doc.toDueItemEntity()) }
            catch (_: Exception) { /* FK parent may not exist */ }
        }
    }

    private suspend fun downloadDuePayments() {
        val docs = userCollection(FirestoreConstants.DUE_PAYMENTS).get().await()
        docs.forEach { doc ->
            try { database.dueDao().insertDuePayment(doc.toDuePaymentEntity()) }
            catch (_: Exception) { /* FK parent may not exist */ }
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
        docs.forEach { it.reference.delete().await() }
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
