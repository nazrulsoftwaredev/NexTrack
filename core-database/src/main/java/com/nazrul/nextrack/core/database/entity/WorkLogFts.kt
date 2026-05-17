package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = WorkLogEntity::class)
@Entity(tableName = "work_logs_fts")
data class WorkLogFts(
    val title: String,
    val notes: String,
    val category: String,
    val location: String
)
