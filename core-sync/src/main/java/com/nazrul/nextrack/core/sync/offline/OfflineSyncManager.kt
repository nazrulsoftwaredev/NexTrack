package com.nazrul.nextrack.core.sync.offline

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nazrul.nextrack.core.database.dao.PendingSyncDao
import com.nazrul.nextrack.core.database.entity.PendingSyncActionEntity
import com.nazrul.nextrack.core.domain.connectivity.ConnectivityObserver
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineSyncManager @Inject constructor(
    private val pendingSyncDao: PendingSyncDao,
    private val connectivityObserver: ConnectivityObserver,
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gson = Gson()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    val pendingCount: Flow<Int> = pendingSyncDao.getPendingCount()

    fun startAutoSync() {
        scope.launch {
            connectivityObserver.isOnline.collect { online ->
                if (online) pushPendingChanges()
            }
        }
    }

    suspend fun queueChange(collection: String, documentId: String, data: Map<String, Any?>) {
        if (documentId == "0" || documentId == "-1") {
            Timber.w("Skipping sync for $collection with invalid documentId: $documentId")
            return
        }
        val uid = firebaseAuth.currentUser?.uid ?: return
        // Filter nulls and fix Gson Double->Long for Firestore
        val cleanData = data.filterValues { it != null }.mapValues { (_, v) ->
            when {
                v is Double && v == v.toLong().toDouble() -> v.toLong()
                else -> v
            }
        }
        if (connectivityObserver.getCurrentStatus()) {
            // Push directly to Firestore
            try {
                firestore.collection("users").document(uid)
                    .collection(collection).document(documentId)
                    .set(cleanData).await()
            } catch (e: Exception) {
                Timber.e(e, "Direct push failed for $collection/$documentId, queuing")
                pendingSyncDao.insert(PendingSyncActionEntity(
                    collection = collection, documentId = documentId,
                    action = "SET", payload = gson.toJson(data)
                ))
            }
        } else {
            // Queue for later
            pendingSyncDao.insert(PendingSyncActionEntity(
                collection = collection, documentId = documentId,
                action = "SET", payload = gson.toJson(data)
            ))
        }
    }

    suspend fun queueDelete(collection: String, documentId: String) {
        val uid = firebaseAuth.currentUser?.uid ?: return
        if (connectivityObserver.getCurrentStatus()) {
            try {
                firestore.collection("users").document(uid)
                    .collection(collection).document(documentId)
                    .delete().await()
            } catch (e: Exception) {
                Timber.e(e, "Direct delete failed, queuing")
                pendingSyncDao.insert(PendingSyncActionEntity(
                    collection = collection, documentId = documentId,
                    action = "DELETE", payload = ""
                ))
            }
        } else {
            pendingSyncDao.insert(PendingSyncActionEntity(
                collection = collection, documentId = documentId,
                action = "DELETE", payload = ""
            ))
        }
    }

    suspend fun pushPendingChanges() {
        val uid = firebaseAuth.currentUser?.uid ?: return
        val pending = pendingSyncDao.getAllPending()
        if (pending.isEmpty()) return

        _isSyncing.value = true
        try {
            for (action in pending) {
                val docRef = firestore.collection("users").document(uid)
                    .collection(action.collection).document(action.documentId)
                when (action.action) {
                    "SET" -> {
                        val type = object : TypeToken<Map<String, Any?>>() {}.type
                        val rawData: Map<String, Any?> = gson.fromJson(action.payload, type)
                        // Filter nulls and fix Gson Double->Long conversion
                        val data = rawData.filterValues { it != null }.mapValues { (_, v) ->
                            when {
                                v is Double && v == v.toLong().toDouble() -> v.toLong()
                                else -> v
                            }
                        }
                        docRef.set(data).await()
                    }
                    "DELETE" -> docRef.delete().await()
                }
                pendingSyncDao.delete(action)
            }
            Timber.d("Pushed ${pending.size} pending changes to Firestore")
        } catch (e: Exception) {
            Timber.e(e, "Failed to push pending changes")
        } finally {
            _isSyncing.value = false
        }
    }
}
