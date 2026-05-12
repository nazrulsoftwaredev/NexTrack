package com.nazrul.nextrack.core.notification.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.domain.repository.NotificationRepository
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class DataArchivalWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val notificationRepository: NotificationRepository,
    private val timelineRepository: TimelineRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val now = System.currentTimeMillis()
        val thirtyDaysAgo = now - (30L * 24 * 60 * 60 * 1000)
        val sixMonthsAgo = now - (180L * 24 * 60 * 60 * 1000)

        val deletedNotifications = notificationRepository.deleteOldReadNotifications(thirtyDaysAgo)
        val deletedTimeline = timelineRepository.deleteOldEntries(sixMonthsAgo)

        Timber.d("DataArchival: cleaned $deletedNotifications notifications, $deletedTimeline timeline entries")
        return Result.success()
    }
}
