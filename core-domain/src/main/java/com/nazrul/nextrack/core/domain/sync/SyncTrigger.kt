package com.nazrul.nextrack.core.domain.sync

interface SyncTrigger {
    suspend fun onDataChanged(collection: String, documentId: String, data: Map<String, Any?>)
    suspend fun onDataDeleted(collection: String, documentId: String)
}
