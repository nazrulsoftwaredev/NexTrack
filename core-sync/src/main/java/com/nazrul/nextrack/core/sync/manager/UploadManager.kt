package com.nazrul.nextrack.core.sync.manager

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nazrul.nextrack.core.database.dao.PendingSyncDao
import com.nazrul.nextrack.core.database.dao.SyncMetadataDao
import com.nazrul.nextrack.core.database.entity.PendingSyncActionEntity
import com.nazrul.nextrack.core.database.entity.SyncMetadataEntity
import com.nazrul.nextrack.core.domain.sync.SyncStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

data class UploadBatch(
    val collection: String,
    val documents: List<Pair<String, Map<String, Any?>>>
)

@Singleton
class UploadManager @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val syncMetadataDao: SyncMetadataDao,
    private val retryManager: RetryManager,
    private val pendingSyncDao: PendingSyncDao
) {
    companion object {
        private const val BATCH_SIZE = 450 // Firestore limit is 500, leave margin
    }

    /**
     * Upload multiple collections in parallel with batched writes.
     * Only uploads documents modified since last successful upload (incremental).
     */
    suspend fun uploadAll(
        uid: String,
        batches: List<UploadBatch>,
        statusFlow: MutableStateFlow<SyncStatus>
    ): Result<Unit> = runCatching {
        coroutineScope {
            batches.map { batch ->
                async { uploadCollection(uid, batch, statusFlow) }
            }.awaitAll()
        }
    }

    private suspend fun uploadCollection(
        uid: String,
        batch: UploadBatch,
        statusFlow: MutableStateFlow<SyncStatus>
    ) {
        if (batch.documents.isEmpty()) return

        val total = batch.documents.size
        var uploaded = 0

        batch.documents.chunked(BATCH_SIZE).forEach { chunk ->
            val writeBatch = firestore.batch()
            val colRef = firestore.collection("users").document(uid).collection(batch.collection)

            chunk.forEach { (docId, data) ->
                val cleanData = cleanForFirestore(data)
                writeBatch.set(colRef.document(docId), cleanData, SetOptions.merge())
            }

            writeBatch.commit().await()
            uploaded += chunk.size
            statusFlow.value = SyncStatus.Uploading(batch.collection, uploaded.toFloat() / total)
        }

        // Update sync metadata
        val now = System.currentTimeMillis()
        val existing = syncMetadataDao.getForCollection(batch.collection)
        if (existing != null) {
            syncMetadataDao.updateLastUpload(batch.collection, now)
        } else {
            syncMetadataDao.upsert(SyncMetadataEntity(
                collection = batch.collection,
                lastSyncTimestamp = now,
                lastSuccessfulUpload = now,
                documentCount = total
            ))
        }

        Timber.d("UploadManager: Uploaded $total docs to ${batch.collection}")
    }

    /**
     * Process the persistent retry queue — push pending actions that are due.
     */
    suspend fun processPendingQueue(uid: String) {
        val retryable = retryManager.getRetryableActions()
        if (retryable.isEmpty()) return

        Timber.d("UploadManager: Processing ${retryable.size} pending actions")

        retryable.forEach { action ->
            retryManager.markInProgress(action)
            try {
                val docRef = firestore.collection("users").document(uid)
                    .collection(action.collection).document(action.documentId)

                when (action.action) {
                    "SET" -> {
                        val data = parsePayload(action.payload)
                        docRef.set(cleanForFirestore(data), SetOptions.merge()).await()
                    }
                    "DELETE" -> docRef.delete().await()
                }
                retryManager.markComplete(action)
            } catch (e: Exception) {
                retryManager.markForRetry(action, e.message ?: "Unknown error")
            }
        }
    }

    private fun parsePayload(json: String): Map<String, Any?> {
        return com.google.gson.Gson().fromJson(
            json, object : com.google.gson.reflect.TypeToken<Map<String, Any?>>() {}.type
        )
    }

    private fun cleanForFirestore(data: Map<String, Any?>): Map<String, Any> {
        return data.filterValues { it != null }.mapValues { (_, v) ->
            when {
                v is Double && v == v.toLong().toDouble() -> v.toLong()
                else -> v!!
            }
        }
    }
}
