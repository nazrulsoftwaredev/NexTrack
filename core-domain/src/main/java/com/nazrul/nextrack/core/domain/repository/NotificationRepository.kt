package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.AppNotification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun getAllNotifications(): Flow<List<AppNotification>>
    fun getUnreadNotifications(): Flow<List<AppNotification>>
    suspend fun insertNotification(notification: AppNotification)
    suspend fun updateNotification(notification: AppNotification)
    suspend fun deleteNotification(notification: AppNotification)
    suspend fun deleteOldReadNotifications(before: Long): Int
    suspend fun markAllAsRead()
    suspend fun clearAllNotifications()
}
