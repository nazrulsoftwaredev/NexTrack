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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class GoalStats(
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val totalSaved: Double = 0.0,
    val totalGoals: Int = 0
)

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

    private val _filter = MutableStateFlow(GoalFilter())
    val filter: StateFlow<GoalFilter> = _filter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    
    val filteredAllGoals: StateFlow<List<Goal>> = combine(goals, _filter, _searchQuery) { list, filter, query ->
        list.asSequence()
            .filter { goal ->
                val matchesQuery = query.isBlank() || goal.title.contains(query, ignoreCase = true)
                val matchesStatus = filter.status == null || 
                    (filter.status == "Active" && !goal.isCompleted) || 
                    (filter.status == "Completed" && goal.isCompleted)
                matchesQuery && matchesStatus
            }
            .sortedWith { a, b ->
                when (filter.sortBy) {
                    GoalSortType.DATE_DESC -> b.createdAt.compareTo(a.createdAt)
                    GoalSortType.DATE_ASC -> a.createdAt.compareTo(b.createdAt)
                    GoalSortType.AMOUNT_DESC -> b.targetAmount.compareTo(a.targetAmount)
                    GoalSortType.AMOUNT_ASC -> a.targetAmount.compareTo(b.targetAmount)
                    GoalSortType.PROGRESS_DESC -> b.progress.compareTo(a.progress)
                }
            }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeGoals: StateFlow<List<Goal>> = goals
        .map { list -> list.filter { !it.isCompleted } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<GoalStats> = goals
        .map { list ->
            GoalStats(
                activeCount = list.count { !it.isCompleted },
                completedCount = list.count { it.isCompleted },
                totalSaved = list.sumOf { it.currentAmount },
                totalGoals = list.size
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GoalStats())

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(status: String?) {
        _filter.value = _filter.value.copy(status = if (status == "All") null else status)
    }

    fun setSort(sortBy: GoalSortType) {
        _filter.value = _filter.value.copy(sortBy = sortBy)
    }

    fun clearFilters() {
        _filter.value = GoalFilter()
    }

    fun applyFilter(newFilter: GoalFilter) {
        _filter.value = newFilter
    }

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
