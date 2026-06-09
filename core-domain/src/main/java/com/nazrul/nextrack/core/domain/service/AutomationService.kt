package com.nazrul.nextrack.core.domain.service

import com.nazrul.nextrack.core.domain.model.WorkLog

interface AutomationService {
    suspend fun onWorkCompleted(workLog: WorkLog)
    suspend fun onTransactionCreated(amount: Double, type: String, walletId: Long)
    suspend fun onGoalProgressUpdated(goalTitle: String, progress: Float)
}
