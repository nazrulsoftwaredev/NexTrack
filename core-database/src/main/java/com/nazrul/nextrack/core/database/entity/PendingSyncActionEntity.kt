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
    val createdAt: Long = System.currentTimeMillis()
)
