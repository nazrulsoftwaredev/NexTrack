package com.nazrul.nextrack.core.notification.dispatcher

import com.nazrul.nextrack.core.notification.NotificationHelper
import com.nazrul.nextrack.core.notification.engine.NotificationPolicy
import com.nazrul.nextrack.core.notification.model.SmartNotification
import com.nazrul.nextrack.core.domain.model.AppNotification
import com.nazrul.nextrack.core.domain.repository.NotificationRepository
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationDispatcher @Inject constructor(
    private val policy: NotificationPolicy,
    private val helper: NotificationHelper,
    private val repository: NotificationRepository
) {
    suspend fun dispatch(notification: SmartNotification) {
        if (!policy.canDeliver(notification)) {
            Timber.d("Notification blocked by policy: ${notification.dedupeKey}")
            return
        }
        helper.show(notification)
        policy.recordDelivery(notification)
        saveToDb(notification)
    }

    suspend fun dispatchImmediate(notification: SmartNotification) {
        // Bypass quiet hours for real-time transaction alerts
        helper.show(notification)
        policy.recordDelivery(notification)
        saveToDb(notification)
    }

    private suspend fun saveToDb(notification: SmartNotification) {
        try {
            repository.insertNotification(
                AppNotification(
                    title = notification.title,
                    content = notification.body,
                    type = notification.type.name,
                    timestamp = notification.timestamp
                )
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to save notification to database")
        }
    }
}
