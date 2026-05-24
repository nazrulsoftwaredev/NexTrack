package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_sync_actions")
data class PendingSyncActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val collection: String,
    val documentId: String,
    val action: String, // "SET" or "DELETE"
    val payload: String, // JSON serialized data
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val maxRetries: Int = 5,
    val nextRetryAt: Long = 0L,
    val lastError: String? = null,
    val status: String = STATUS_PENDING // PENDING, IN_PROGRESS, FAILED, DEAD_LETTER
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_IN_PROGRESS = "IN_PROGRESS"
        const val STATUS_FAILED = "FAILED"
        const val STATUS_DEAD_LETTER = "DEAD_LETTER"
    }
}
