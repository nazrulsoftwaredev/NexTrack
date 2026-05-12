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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    private val pushMutex = Mutex()
    private var autoSyncJob: Job? = null

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    val pendingCount: Flow<Int> = pendingSyncDao.getPendingCount()

    fun startAutoSync() {
        if (autoSyncJob?.isActive == true) return
        autoSyncJob = scope.launch {
            connectivityObserver.isOnline.collect { online ->
                if (online) pushPendingChanges()
            }
        }
    }

    suspend fun queueChange(collection: String, documentId: String, data: Map<String, Any?>) {
        if (documentId == "0" || documentId == "-1") return
        val uid = firebaseAuth.currentUser?.uid ?: return
        val cleanData = cleanForFirestore(data)
        if (connectivityObserver.getCurrentStatus()) {
            try {
                firestore.collection("users").document(uid)
                    .collection(collection).document(documentId)
                    .set(cleanData).await()
            } catch (e: Exception) {
                Timber.e(e, "Direct push failed, queuing")
                pendingSyncDao.insert(PendingSyncActionEntity(
                    collection = collection, documentId = documentId,
                    action = "SET", payload = gson.toJson(data)
                ))
            }
        } else {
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

    suspend fun pushPendingChanges() = pushMutex.withLock {
        val uid = firebaseAuth.currentUser?.uid ?: return
        val pending = pendingSyncDao.getAllPending()
        if (pending.isEmpty()) return

        _isSyncing.value = true
        try {
            pending.chunked(400).forEach { batch ->
                retryWithBackoff {
                    val writeBatch = firestore.batch()
                    batch.forEach { action ->
                        val docRef = firestore.collection("users").document(uid)
                            .collection(action.collection).document(action.documentId)
                        when (action.action) {
                            "SET" -> {
                                val type = object : TypeToken<Map<String, Any?>>() {}.type
                                val rawData: Map<String, Any?> = gson.fromJson(action.payload, type)
                                writeBatch.set(docRef, cleanForFirestore(rawData))
                            }
                            "DELETE" -> writeBatch.delete(docRef)
                        }
                    }
                    writeBatch.commit().await()
                }
                batch.forEach { pendingSyncDao.delete(it) }
            }
            Timber.d("Pushed ${pending.size} pending changes via WriteBatch")
        } catch (e: Exception) {
            Timber.e(e, "Failed to push pending changes after retries")
        } finally {
            _isSyncing.value = false
        }
    }

    private fun cleanForFirestore(data: Map<String, Any?>): Map<String, Any> {
        return data.filterValues { it != null }.mapValues { (_, v) ->
            when {
                v is Double && v == v.toLong().toDouble() -> v.toLong()
                else -> v!!
            }
        }
    }

    private suspend fun retryWithBackoff(maxRetries: Int = 3, block: suspend () -> Unit) {
        var attempt = 0
        while (true) {
            try {
                block()
                return
            } catch (e: Exception) {
                attempt++
                if (attempt >= maxRetries) throw e
                kotlinx.coroutines.delay(1000L * (1 shl attempt)) // 2s, 4s, 8s
            }
        }
    }
}
