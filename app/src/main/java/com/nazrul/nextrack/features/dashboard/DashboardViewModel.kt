package com.nazrul.nextrack.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.analytics.AnalyticsEngine
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.usecase.transaction.GetTransactionsUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.AddWalletUseCase
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.GetWorkLogsUseCase
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.usecase.due.AddDueUseCase
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import java.util.Calendar

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val getWorkLogsUseCase: GetWorkLogsUseCase,
    private val getGoalsUseCase: GetGoalsUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val addWalletUseCase: AddWalletUseCase,
    private val addDueUseCase: AddDueUseCase,
    private val dueRepository: DueRepository,
    private val analyticsEngine: AnalyticsEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboardData()
    }

    fun addTransaction(walletId: Long, amount: Double, type: String, category: String, note: String) {
        viewModelScope.launch {
            addTransactionUseCase(
                Transaction(
                    walletId = walletId,
                    amount = amount,
                    type = type,
                    category = category,
                    note = note,
                    date = System.currentTimeMillis()
                )
            )
        }
    }

    fun addWallet(name: String, type: String, accountNumber: String?, balance: Double) {
        viewModelScope.launch {
            addWalletUseCase(
                Wallet(
                    name = name,
                    type = type,
                    accountNumber = accountNumber,
                    balance = balance
                )
            )
        }
    }

    fun addDue(networkEntityId: Long, amount: Double, dueDate: Long, type: DueType, notes: String) {
        viewModelScope.launch {
            addDueUseCase(
                Due(
                    networkEntityId = networkEntityId,
                    type = type,
                    totalAmount = amount,
                    dueDate = dueDate,
                    status = "Pending",
                    notes = notes
                )
            )
        }
    }

    private fun loadDashboardData() {
        viewModelScope.launch {
            combine(
                getWalletsUseCase(),
                getTransactionsUseCase(),
                getWorkLogsUseCase(),
                getGoalsUseCase(),
                getNetworkEntitiesUseCase(),
                dueRepository.getAllDues(),
                analyticsEngine.getSmartInsights()
            ) { array ->
                @Suppress("UNCHECKED_CAST")
                val wallets = array[0] as List<Wallet>
                @Suppress("UNCHECKED_CAST")
                val transactions = array[1] as List<Transaction>
                @Suppress("UNCHECKED_CAST")
                val workLogs = array[2] as List<WorkLog>
                @Suppress("UNCHECKED_CAST")
                val goals = array[3] as List<Goal>
                @Suppress("UNCHECKED_CAST")
                val networkEntities = array[4] as List<NetworkEntity>
                @Suppress("UNCHECKED_CAST")
                val dues = array[5] as List<Due>
                @Suppress("UNCHECKED_CAST")
                val insights = array[6] as List<String>

                val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                
                val monthlyTransactions = transactions.filter {
                    val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                    cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
                }

                val monthlyIncome = monthlyTransactions.filter { it.type == "Income" }.sumOf { it.amount }
                val monthlyExpense = monthlyTransactions.filter { it.type == "Expense" }.sumOf { it.amount }

                val pendingReceivables = dues.filter { it.type == DueType.Receivable && it.status != "Paid" }.sumOf { it.totalAmount - it.paidAmount }
                val pendingPayables = dues.filter { it.type == DueType.Payable && it.status != "Paid" }.sumOf { it.totalAmount - it.paidAmount }

                DashboardUiState(
                    totalBalance = wallets.sumOf { it.balance },
                    pendingReceivables = pendingReceivables,
                    pendingPayables = pendingPayables,
                    monthlyIncome = monthlyIncome,
                    monthlyExpense = monthlyExpense,
                    todayWorkCount = workLogs.count { it.status == "Scheduled" || it.status == "Ongoing" },
                    recentTransactions = transactions.take(5),
                    upcomingWork = workLogs.filter { it.status == "Scheduled" }.take(3),
                    smartInsights = insights,
                    wallets = wallets,
                    activeGoals = goals.filter { !it.isCompleted }.take(3),
                    networkEntities = networkEntities,
                    isLoading = false
                )
            }.collect {
                _uiState.value = it
            }
        }
    }
}
