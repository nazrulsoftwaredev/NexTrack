package com.nazrul.nextrack.features.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.usecase.goal.AddGoalContributionUseCase
import com.nazrul.nextrack.core.domain.usecase.goal.AddGoalUseCase
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val getGoalsUseCase: GetGoalsUseCase,
    private val addGoalUseCase: AddGoalUseCase,
    private val addGoalContributionUseCase: AddGoalContributionUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    init {
        viewModelScope.launch { syncOrchestrator.syncGoals() }
    }


    val goals: StateFlow<List<Goal>> = getGoalsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addGoal(title: String, targetAmount: Double, deadline: Long? = null) {
        viewModelScope.launch {
            addGoalUseCase(Goal(title = title, targetAmount = targetAmount, deadline = deadline))
            com.nazrul.nextrack.core.ui.components.ToastChannel.goal("Goal created • $title")
        }
    }

    fun contributeToGoal(goalId: Long, amount: Double, walletId: Long) {
        if (amount <= 0) return
        viewModelScope.launch {
            addGoalContributionUseCase(goalId, amount, walletId)
            com.nazrul.nextrack.core.ui.components.ToastChannel.goal("Contributed ৳$amount")
        }
    }
}
