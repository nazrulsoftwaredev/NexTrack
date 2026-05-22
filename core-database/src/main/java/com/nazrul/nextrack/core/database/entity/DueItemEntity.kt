package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "due_items",
    foreignKeys = [
        ForeignKey(
            entity = DueEntity::class,
            parentColumns = ["id"],
            childColumns = ["dueId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dueId")]
)
data class DueItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dueId: Long,
    val name: String,
    val quantity: Double = 1.0,
    val unitPrice: Double,
    val addedAt: Long = System.currentTimeMillis(),
    val isPaid: Boolean = false
)
