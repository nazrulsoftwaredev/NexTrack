package com.nazrul.nextrack.core.domain.service

import com.nazrul.nextrack.core.domain.model.WorkLog

interface AutomationService {
    suspend fun onWorkCompleted(workLog: WorkLog)
    suspend fun onTransactionCreated(amount: Double, category: String)
    // Add more as needed by PRD 8.2
}
