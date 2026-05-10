package com.nazrul.nextrack.core.notification.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.notification.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class OverdueDueWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val dueRepository: DueRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val currentTime = System.currentTimeMillis()
        val allDues = dueRepository.getAllDues().first()
        
        val overdueDues = allDues.filter { 
            it.status != "Paid" && it.dueDate < currentTime 
        }

        if (overdueDues.isNotEmpty()) {
            notificationHelper.showNotification(
                title = "Overdue Dues",
                content = "You have ${overdueDues.size} overdue payments pending."
            )
        }

        return Result.success()
    }
}
