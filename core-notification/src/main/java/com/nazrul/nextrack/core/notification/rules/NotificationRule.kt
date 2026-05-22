package com.nazrul.nextrack.core.notification.rules

import com.nazrul.nextrack.core.notification.model.SmartNotification

interface NotificationRule {
    suspend fun evaluate(): List<SmartNotification>
}
