package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val collection: String,
    val lastSyncTimestamp: Long = 0L,
    val lastSuccessfulUpload: Long = 0L,
    val lastSuccessfulDownload: Long = 0L,
    val documentCount: Int = 0,
    val lastError: String? = null,
    val lastErrorTimestamp: Long? = null
)
