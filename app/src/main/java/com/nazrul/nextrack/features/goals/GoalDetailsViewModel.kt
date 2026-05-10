package com.nazrul.nextrack.features.goals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.usecase.goal.AddGoalContributionUseCase
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.GetTransactionsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GoalDetailsUiState(
    val goal: Goal? = null,
    val recentTransactions: List<Transaction> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class GoalDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getGoalUseCase: GetGoalUseCase,
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addGoalContributionUseCase: AddGoalContributionUseCase
) : ViewModel() {

    private val goalId: Long = checkNotNull(savedStateHandle["goalId"])

    private val _uiState = MutableStateFlow(GoalDetailsUiState())
    val uiState: StateFlow<GoalDetailsUiState> = _uiState.asStateFlow()

    init {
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
                    val filteredTransactions = transactions.filter { 
                        it.category == "Goal: ${goal.title}" 
                    }.sortedByDescending { it.date }.take(10)
                    
                    GoalDetailsUiState(
                        goal = goal,
                        recentTransactions = filteredTransactions,
                        wallets = wallets,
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
        viewModelScope.launch {
            addGoalContributionUseCase(goalId, amount, walletId)
            // Reload to show update. In a real app, combine would handle this if GetGoalUseCase returned a Flow.
            val goal = getGoalUseCase(goalId)
            _uiState.update { it.copy(goal = goal) }
        }
    }
}
