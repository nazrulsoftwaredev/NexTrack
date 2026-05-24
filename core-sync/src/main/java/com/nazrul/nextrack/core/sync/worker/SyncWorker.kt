package com.nazrul.nextrack.core.sync.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.google.firebase.auth.FirebaseAuth
import com.nazrul.nextrack.core.database.dao.PendingSyncDao
import com.nazrul.nextrack.core.sync.manager.RetryManager
import com.nazrul.nextrack.core.sync.manager.UploadManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.util.concurrent.TimeUnit

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val uploadManager: UploadManager,
    private val retryManager: RetryManager,
    private val pendingSyncDao: PendingSyncDao,
    private val firebaseAuth: FirebaseAuth
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            Timber.w("SyncWorker: No authenticated user, skipping")
            return Result.success()
        }

        return try {
            // Process pending retry queue
            uploadManager.processPendingQueue(uid)

            val deadLetterCount = retryManager.getDeadLetterCount()
            if (deadLetterCount > 0) {
                Timber.w("SyncWorker: $deadLetterCount actions in dead letter queue")
            }

            Timber.d("SyncWorker: Completed successfully")
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "SyncWorker: Failed")
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "nextrack_sync"
        private const val PERIODIC_WORK_NAME = "nextrack_periodic_sync"

        fun buildOneTimeRequest(): OneTimeWorkRequest {
            return OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
        }

        fun buildPeriodicRequest(): PeriodicWorkRequest {
            return PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
        }

        fun enqueueOneTime(workManager: WorkManager) {
            workManager.enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                buildOneTimeRequest()
            )
        }

        fun enqueuePeriodic(workManager: WorkManager) {
            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                buildPeriodicRequest()
            )
        }

        fun cancel(workManager: WorkManager) {
            workManager.cancelUniqueWork(WORK_NAME)
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }
}
