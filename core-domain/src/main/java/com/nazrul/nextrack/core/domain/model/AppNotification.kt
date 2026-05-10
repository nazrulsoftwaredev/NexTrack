package com.nazrul.nextrack.core.domain.model

data class AppNotification(
    val id: Long = 0,
    val title: String,
    val content: String,
    val type: String,
    val timestamp: Long,
    val isRead: Boolean = false
)
