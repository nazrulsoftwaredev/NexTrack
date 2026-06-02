package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.NotificationDao
import com.nazrul.nextrack.core.domain.model.AppNotification
import com.nazrul.nextrack.core.domain.repository.NotificationRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val dao: NotificationDao,
    private val syncTrigger: SyncTrigger
) : NotificationRepository {
    override fun getAllNotifications(): Flow<List<AppNotification>> {
        return dao.getAllNotifications().map { list -> list.map { it.toModel() } }
    }

    override fun getUnreadNotifications(): Flow<List<AppNotification>> {
        return dao.getUnreadNotifications().map { list -> list.map { it.toModel() } }
    }

    override suspend fun insertNotification(notification: AppNotification) {
        dao.insertNotification(notification.toEntity())
        syncTrigger.onDataChanged("notifications", notification.id.toString(), mapOf(
            "id" to notification.id, "title" to notification.title, "content" to notification.content,
            "type" to notification.type, "timestamp" to notification.timestamp, "isRead" to notification.isRead
        ))
    }

    override suspend fun updateNotification(notification: AppNotification) {
        dao.updateNotification(notification.toEntity())
        syncTrigger.onDataChanged("notifications", notification.id.toString(), mapOf(
            "id" to notification.id, "title" to notification.title, "content" to notification.content,
            "type" to notification.type, "timestamp" to notification.timestamp, "isRead" to notification.isRead
        ))
    }

    override suspend fun deleteNotification(notification: AppNotification) {
        dao.deleteNotification(notification.toEntity())
        syncTrigger.onDataDeleted("notifications", notification.id.toString())
    }

    override suspend fun deleteOldReadNotifications(before: Long): Int {
        return dao.deleteOldReadNotifications(before)
    }

    override suspend fun markAllAsRead() {
        dao.markAllAsRead()
        syncTrigger.onDataChanged("notifications", "bulk_update", emptyMap())
    }

    override suspend fun clearAllNotifications() {
        dao.clearAllNotifications()
        syncTrigger.onDataDeleted("notifications", "all")
    }
}
