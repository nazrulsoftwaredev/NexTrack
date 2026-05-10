package com.nazrul.nextrack.core.automation

import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.service.AutomationService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed class AutomationEvent {
    data class SuggestIncome(val workLog: WorkLog) : AutomationEvent()
    data class TransactionDetected(val amount: Double, val category: String) : AutomationEvent()
    data class GoalProgressUpdated(val goalTitle: String, val progress: Float) : AutomationEvent()
}

@Singleton
class AutomationManager @Inject constructor() : AutomationService {
    private val _events = MutableSharedFlow<AutomationEvent>()
    val events: SharedFlow<AutomationEvent> = _events.asSharedFlow()

    override suspend fun onWorkCompleted(workLog: WorkLog) {
        _events.emit(AutomationEvent.SuggestIncome(workLog))
    }

    override suspend fun onTransactionCreated(amount: Double, category: String) {
        _events.emit(AutomationEvent.TransactionDetected(amount, category))
    }

    suspend fun onGoalProgressUpdated(goalTitle: String, progress: Float) {
        _events.emit(AutomationEvent.GoalProgressUpdated(goalTitle, progress))
    }
}
