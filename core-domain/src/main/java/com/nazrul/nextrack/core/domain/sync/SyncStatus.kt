package com.nazrul.nextrack.core.domain.sync

sealed class SyncStatus {
    object Idle : SyncStatus()
    data class Uploading(val collection: String, val progress: Float) : SyncStatus()
    data class Downloading(val collection: String, val progress: Float) : SyncStatus()
    data class Retrying(val attempt: Int, val maxAttempts: Int, val collection: String) : SyncStatus()
    data class Conflict(val collection: String, val documentId: String) : SyncStatus()
    data class Error(val error: SyncErrorInfo) : SyncStatus()
    data class Success(val timestamp: Long) : SyncStatus()
}

data class SyncErrorInfo(
    val message: String,
    val collection: String? = null,
    val documentId: String? = null,
    val cause: Throwable? = null,
    val isRetryable: Boolean = true
)
