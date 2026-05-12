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
        val entity = PendingSyncActionEntity(
            collection = collection,
            documentId = documentId,
            action = "SET",
            payload = gson.toJson(data)
        )
        pendingSyncDao.insert(entity)
        if (connectivityObserver.getCurrentStatus()) pushPendingChanges()
    }

    suspend fun queueDelete(collection: String, documentId: String) {
        val entity = PendingSyncActionEntity(
            collection = collection,
            documentId = documentId,
            action = "DELETE",
            payload = ""
        )
        pendingSyncDao.insert(entity)
        if (connectivityObserver.getCurrentStatus()) pushPendingChanges()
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
                        val data: Map<String, Any?> = gson.fromJson(action.payload, type)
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
