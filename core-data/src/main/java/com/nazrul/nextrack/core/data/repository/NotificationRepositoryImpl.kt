package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.NotificationDao
import com.nazrul.nextrack.core.domain.model.AppNotification
import com.nazrul.nextrack.core.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val dao: NotificationDao
) : NotificationRepository {
    override fun getAllNotifications(): Flow<List<AppNotification>> {
        return dao.getAllNotifications().map { list -> list.map { it.toModel() } }
    }

    override fun getUnreadNotifications(): Flow<List<AppNotification>> {
        return dao.getUnreadNotifications().map { list -> list.map { it.toModel() } }
    }

    override suspend fun insertNotification(notification: AppNotification) {
        dao.insertNotification(notification.toEntity())
    }

    override suspend fun updateNotification(notification: AppNotification) {
        dao.updateNotification(notification.toEntity())
    }

    override suspend fun deleteNotification(notification: AppNotification) {
        dao.deleteNotification(notification.toEntity())
    }

    override suspend fun deleteOldReadNotifications(before: Long): Int {
        return dao.deleteOldReadNotifications(before)
    }
}
