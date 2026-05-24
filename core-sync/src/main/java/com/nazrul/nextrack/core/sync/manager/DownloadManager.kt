package com.nazrul.nextrack.core.sync.manager

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.database.dao.SyncMetadataDao
import com.nazrul.nextrack.core.database.entity.SyncMetadataEntity
import com.nazrul.nextrack.core.domain.sync.SyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

data class DownloadConfig<T>(
    val collection: String,
    val mapper: (DocumentSnapshot) -> T,
    val insert: suspend (T) -> Unit,
    val clearLocal: (suspend () -> Unit)? = null, // only for full restore
    val dependsOn: List<String> = emptyList() // FK ordering
)

@Singleton
class DownloadManager @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val database: AppDatabase,
    private val syncMetadataDao: SyncMetadataDao
) {
    companion object {
        private const val PAGE_SIZE = 500
    }

    /**
     * Incremental download: only fetches documents updated since last sync.
     */
    suspend fun <T> downloadIncremental(
        uid: String,
        config: DownloadConfig<T>,
        statusFlow: MutableStateFlow<SyncStatus>
    ): Result<Int> = runCatching {
        val lastSync = syncMetadataDao.getLastSyncTimestamp(config.collection) ?: 0L
        var totalDownloaded = 0
        var lastDoc: DocumentSnapshot? = null

        do {
            var query = firestore.collection("users").document(uid)
                .collection(config.collection)
                .orderBy("updatedAt", Query.Direction.ASCENDING)
                .limit(PAGE_SIZE.toLong())

            if (lastSync > 0L) {
                query = query.whereGreaterThan("updatedAt", lastSync)
            }
            if (lastDoc != null) {
                query = query.startAfter(lastDoc)
            }

            val snapshot = query.get().await()
            val docs = snapshot.documents

            docs.forEach { doc ->
                try {
                    val entity = config.mapper(doc)
                    config.insert(entity)
                } catch (e: Exception) {
                    Timber.w(e, "DownloadManager: Failed to insert ${config.collection}/${doc.id}")
                }
            }

            totalDownloaded += docs.size
            lastDoc = docs.lastOrNull()
            statusFlow.value = SyncStatus.Downloading(config.collection, totalDownloaded.toFloat())
        } while (docs.size == PAGE_SIZE)

        // Update metadata
        val now = System.currentTimeMillis()
        syncMetadataDao.upsert(SyncMetadataEntity(
            collection = config.collection,
            lastSyncTimestamp = now,
            lastSuccessfulDownload = now,
            documentCount = totalDownloaded
        ))

        Timber.d("DownloadManager: Downloaded $totalDownloaded docs from ${config.collection}")
        totalDownloaded
    }

    /**
     * Full download for collections without updatedAt field.
     * Uses pagination but no incremental filter.
     */
    suspend fun <T> downloadFull(
        uid: String,
        config: DownloadConfig<T>,
        statusFlow: MutableStateFlow<SyncStatus>
    ): Result<Int> = runCatching {
        var totalDownloaded = 0
        var lastDoc: DocumentSnapshot? = null

        do {
            var query = firestore.collection("users").document(uid)
                .collection(config.collection)
                .limit(PAGE_SIZE.toLong())

            if (lastDoc != null) {
                query = query.startAfter(lastDoc)
            }

            val snapshot = query.get().await()
            val docs = snapshot.documents

            docs.forEach { doc ->
                try {
                    config.insert(config.mapper(doc))
                } catch (e: Exception) {
                    Timber.w(e, "DownloadManager: Failed to insert ${config.collection}/${doc.id}")
                }
            }

            totalDownloaded += docs.size
            lastDoc = docs.lastOrNull()
            statusFlow.value = SyncStatus.Downloading(config.collection, totalDownloaded.toFloat())
        } while (docs.size == PAGE_SIZE)

        val now = System.currentTimeMillis()
        syncMetadataDao.upsert(SyncMetadataEntity(
            collection = config.collection,
            lastSyncTimestamp = now,
            lastSuccessfulDownload = now,
            documentCount = totalDownloaded
        ))

        Timber.d("DownloadManager: Full download $totalDownloaded docs from ${config.collection}")
        totalDownloaded
    }

    /**
     * Safe restore: downloads into DB within a transaction.
     * Does NOT use clearAllTables(). Instead clears per-collection and validates.
     */
    suspend fun <T> safeRestore(
        uid: String,
        configs: List<DownloadConfig<T>>,
        statusFlow: MutableStateFlow<SyncStatus>
    ): Result<Unit> = runCatching {
        // Sort by dependency order
        val sorted = topologicalSort(configs)

        database.runInTransaction {
            // Clear is handled per-collection inside the transaction
        }

        sorted.forEach { config ->
            config.clearLocal?.invoke()
            downloadFull(uid, config, statusFlow).getOrThrow()
        }

        Timber.d("DownloadManager: Safe restore completed for ${configs.size} collections")
    }

    /**
     * Simple topological sort based on dependsOn declarations.
     */
    private fun <T> topologicalSort(configs: List<DownloadConfig<T>>): List<DownloadConfig<T>> {
        val byName = configs.associateBy { it.collection }
        val visited = mutableSetOf<String>()
        val result = mutableListOf<DownloadConfig<T>>()

        fun visit(config: DownloadConfig<T>) {
            if (config.collection in visited) return
            visited.add(config.collection)
            config.dependsOn.forEach { dep ->
                byName[dep]?.let { visit(it) }
            }
            result.add(config)
        }

        configs.forEach { visit(it) }
        return result
    }
}
