package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "activity_timeline",
    indices = [Index("networkEntityId"), Index("timestamp")]
)
data class TimelineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val type: String, // WORK, TRANSACTION, DUE, etc.
    val timestamp: Long,
    val linkedId: Long? = null, // ID of the related entry (e.g., transactionId)
    val networkEntityId: Long? = null // Associated contact ID
)
