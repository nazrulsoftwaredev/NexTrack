package com.nazrul.nextrack.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val getGoalsUseCase: GetGoalsUseCase,
    private val dueRepository: DueRepository,
    private val transactionRepository: TransactionRepository,
    private val workLogRepository: WorkLogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadDashboardData()
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            loadDashboardData()
            kotlinx.coroutines.delay(300)
            _isRefreshing.value = false
        }
    }

    private fun loadDashboardData() {
        val now = Calendar.getInstance()

        val startOfMonth = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfMonth = Calendar.getInstance().apply {
            timeInMillis = startOfMonth
            add(Calendar.MONTH, 1)
        }.timeInMillis

        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfWeek = Calendar.getInstance().apply {
            timeInMillis = startOfToday
            add(Calendar.DAY_OF_YEAR, 7)
        }.timeInMillis

        viewModelScope.launch {
            combine(
                getWalletsUseCase(),
                transactionRepository.getRecentTransactions(5),
                workLogRepository.getWorkLogsByDateRange(startOfToday, endOfWeek),
                getGoalsUseCase().map { goals -> goals.filter { !it.isCompleted }.take(3) },
                dueRepository.getAllDues(),
                transactionRepository.getDashboardSummary(startOfMonth, endOfMonth)
            ) { array ->
                val wallets = array[0] as List<Wallet>
                val recentTransactions = array[1] as List<Transaction>
                val weeklyWorkLogs = array[2] as List<WorkLog>
                val activeGoals = array[3] as List<Goal>
                val dues = array[4] as List<Due>
                val monthlySummary = array[5] as DashboardSummary

                val pendingReceivables = dues.filter { it.type == DueType.Receivable && it.status != "Paid" }
                    .sumOf { it.totalAmount - it.paidAmount }
                val pendingPayables = dues.filter { it.type == DueType.Payable && it.status != "Paid" }
                    .sumOf { it.totalAmount - it.paidAmount }

                DashboardUiState(
                    totalBalance = wallets.sumOf { it.balance },
                    pendingReceivables = pendingReceivables,
                    pendingPayables = pendingPayables,
                    monthlyIncome = monthlySummary.income,
                    monthlyExpense = monthlySummary.expense,
                    todayWorkCount = weeklyWorkLogs.count { it.status == "Scheduled" || it.status == "Ongoing" },
                    recentTransactions = recentTransactions,
                    upcomingWork = weeklyWorkLogs.filter { it.status == "Scheduled" }.take(3),
                    weeklyWorkLogs = weeklyWorkLogs,
                    wallets = wallets,
                    activeGoals = activeGoals,
                    networkEntities = emptyList(),
                    isLoading = false
                )
            }.collect {
                _uiState.value = it
            }
        }
    }
}
