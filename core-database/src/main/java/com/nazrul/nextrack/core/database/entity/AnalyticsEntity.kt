package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "analytics_cache")
data class AnalyticsEntity(
    @PrimaryKey
    val key: String, // e.g., "best_client", "busiest_day"
    val value: String, // JSON or simple string
    val lastUpdated: Long
)
