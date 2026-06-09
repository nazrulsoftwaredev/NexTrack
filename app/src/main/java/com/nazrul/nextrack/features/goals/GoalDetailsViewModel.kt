package com.nazrul.nextrack.features.goals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import com.nazrul.nextrack.core.domain.usecase.goal.AddGoalContributionUseCase
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.GetTransactionsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

data class GoalDetailsUiState(
    val goal: Goal? = null,
    val recentTransactions: List<Transaction> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val trendPoints: List<Float> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class GoalDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getGoalUseCase: GetGoalUseCase,
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addGoalContributionUseCase: AddGoalContributionUseCase,
    private val goalRepository: GoalRepository,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    private val goalId: Long = checkNotNull(savedStateHandle["goalId"])

    private val _uiState = MutableStateFlow(GoalDetailsUiState())
    val uiState: StateFlow<GoalDetailsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { syncOrchestrator.syncGoals() }
        loadGoalDetails()
    }

    private fun loadGoalDetails() {
        viewModelScope.launch {
            val goal = getGoalUseCase(goalId)
            if (goal != null) {
                combine(
                    getTransactionsUseCase(),
                    getWalletsUseCase()
                ) { transactions, wallets ->
                    val goalTransactions = transactions.filter { 
                        it.category == "Goal: ${goal.title}" 
                    }.sortedBy { it.date }
                    
                    val filteredTransactions = goalTransactions.sortedByDescending { it.date }.take(10)
                    
                    // Compute trend points (cumulative growth)
                    var cumulative = 0.0
                    val points = mutableListOf<Float>()
                    if (goalTransactions.isEmpty()) {
                        points.add(0f)
                    } else {
                        goalTransactions.forEach { 
                            cumulative += it.amount
                            points.add((cumulative / goal.targetAmount).toFloat().coerceIn(0f, 1f))
                        }
                    }
                    
                    GoalDetailsUiState(
                        goal = goal,
                        recentTransactions = filteredTransactions,
                        wallets = wallets,
                        trendPoints = points,
                        isLoading = false
                    )
                }.collect {
                    _uiState.value = it
                }
            } else {
                _uiState.value = GoalDetailsUiState(isLoading = false)
            }
        }
    }

    fun contribute(amount: Double, walletId: Long) {
        if (amount <= 0) return
        viewModelScope.launch {
            try {
                addGoalContributionUseCase(goalId, amount, walletId)
                val goal = getGoalUseCase(goalId)
                _uiState.update { it.copy(goal = goal) }
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Contribution failed: ${e.message}")
            }
        }
    }

    fun deleteGoal(onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                _uiState.value.goal?.let { goalRepository.deleteGoal(it) }
                com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Goal deleted")
                onDeleted()
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Delete failed: ${e.message}")
            }
        }
    }

    fun updateGoal(goal: Goal) {
        viewModelScope.launch {
            try {
                goalRepository.updateGoal(goal)
                _uiState.update { it.copy(goal = goal) }
                com.nazrul.nextrack.core.ui.components.ToastChannel.success("Goal updated")
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Update failed: ${e.message}")
            }
        }
    }
}
