package com.nazrul.nextrack.core.domain.model

data class TimelineEntry(
    val id: Long = 0,
    val title: String,
    val content: String,
    val type: String,
    val timestamp: Long,
    val linkedId: Long? = null,
    val networkEntityId: Long? = null
)
