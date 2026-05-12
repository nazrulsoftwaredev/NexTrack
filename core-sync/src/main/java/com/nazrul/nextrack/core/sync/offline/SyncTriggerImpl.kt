package com.nazrul.nextrack.core.sync.offline

import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncTriggerImpl @Inject constructor(
    private val offlineSyncManager: OfflineSyncManager
) : SyncTrigger {
    override suspend fun onDataChanged(collection: String, documentId: String, data: Map<String, Any?>) {
        offlineSyncManager.queueChange(collection, documentId, data)
    }

    override suspend fun onDataDeleted(collection: String, documentId: String) {
        offlineSyncManager.queueDelete(collection, documentId)
    }
}
