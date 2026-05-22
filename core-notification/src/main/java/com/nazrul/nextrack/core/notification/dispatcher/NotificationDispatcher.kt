package com.nazrul.nextrack.core.notification.dispatcher

import com.nazrul.nextrack.core.notification.NotificationHelper
import com.nazrul.nextrack.core.notification.engine.NotificationPolicy
import com.nazrul.nextrack.core.notification.model.SmartNotification
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationDispatcher @Inject constructor(
    private val policy: NotificationPolicy,
    private val helper: NotificationHelper
) {
    fun dispatch(notification: SmartNotification) {
        if (!policy.canDeliver(notification)) {
            Timber.d("Notification blocked by policy: ${notification.dedupeKey}")
            return
        }
        helper.show(notification)
        policy.recordDelivery(notification)
    }

    fun dispatchImmediate(notification: SmartNotification) {
        // Bypass quiet hours for real-time transaction alerts
        helper.show(notification)
        policy.recordDelivery(notification)
    }
}
