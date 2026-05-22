package com.nazrul.nextrack.core.notification.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.notification.engine.NotificationEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class SmartNotificationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val engine: NotificationEngine
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            engine.run()
            Timber.d("SmartNotificationWorker: engine run complete")
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "SmartNotificationWorker failed")
            Result.retry()
        }
    }
}
