package com.nazrul.nextrack.core.domain.usecase.notification

import com.nazrul.nextrack.core.domain.model.AppNotification
import com.nazrul.nextrack.core.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetUnreadNotifications @Inject constructor(
    private val repository: NotificationRepository
) {
    operator fun invoke(): Flow<List<AppNotification>> {
        return repository.getUnreadNotifications()
    }
}
