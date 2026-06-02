package com.nazrul.nextrack.features.network

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntityByIdUseCase
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface NetworkDetailsUiState {
    object Loading : NetworkDetailsUiState
    data class Success(
        val entity: NetworkEntity,
        val analytics: MemberAnalytics,
        val dues: List<Due>,
        val recentTransactions: List<Transaction>,
        val totalReceivable: Double,
        val totalPayable: Double
    ) : NetworkDetailsUiState
    data class Error(val message: String) : NetworkDetailsUiState
}

@HiltViewModel
class NetworkDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getNetworkEntityByIdUseCase: GetNetworkEntityByIdUseCase,
    private val dueRepository: DueRepository,
    private val transactionRepository: TransactionRepository,
    private val workLogRepository: WorkLogRepository,
    private val syncOrchestrator: SyncOrchestrator,
) : ViewModel() {

    private val memberId: Long = checkNotNull(savedStateHandle["memberId"])

    private val _uiState = MutableStateFlow<NetworkDetailsUiState>(NetworkDetailsUiState.Loading)
    val uiState: StateFlow<NetworkDetailsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { syncOrchestrator.syncNetwork() }
        loadMemberDetails()
    }

    private fun loadMemberDetails() {
        viewModelScope.launch {
            combine(
                flow { emit(getNetworkEntityByIdUseCase(memberId)) },
                dueRepository.getDuesByClient(memberId),
                transactionRepository.getTransactionsByNetworkEntity(memberId),
                workLogRepository.getWorkLogsByClient(memberId)
            ) { entity, dues, transactions, workLogs ->
                if (entity == null) {
                    NetworkDetailsUiState.Error("Member not found")
                } else {
                    val analytics = computeAnalytics(entity, transactions, workLogs, dues)
                    val totalReceivable = dues.filter { it.type == DueType.Receivable }.sumOf { it.remainingAmount }
                    val totalPayable = dues.filter { it.type == DueType.Payable }.sumOf { it.remainingAmount }

                    NetworkDetailsUiState.Success(
                        entity = entity,
                        analytics = analytics,
                        dues = dues,
                        recentTransactions = transactions.take(5),
                        totalReceivable = totalReceivable,
                        totalPayable = totalPayable
                    )
                }
            }.catch { e ->
                _uiState.value = NetworkDetailsUiState.Error(e.message ?: "Unknown error")
            }.collect {
                _uiState.value = it
            }
        }
    }

    private fun computeAnalytics(
        entity: NetworkEntity,
        transactions: List<Transaction>,
        workLogs: List<WorkLog>,
        dues: List<Due>
    ): MemberAnalytics {
        val totalIncome = transactions.filter { it.type == "Income" }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == "Expense" }.sumOf { it.amount }
        // Include due payments received from this member
        val totalDuePaymentsReceived = dues.filter { it.type == DueType.Receivable }.sumOf { it.paidAmount }
        val effectiveIncome = totalIncome + totalDuePaymentsReceived
        val completedProjects = workLogs.count { it.status == "Completed" }
        val avgProjectValue = if (workLogs.isNotEmpty()) workLogs.sumOf { it.income } / workLogs.size else 0.0

        val completedDues = dues.filter { it.isCompleted }
        val onTime = completedDues.count { it.paidAmount >= it.totalAmount }
        val late = completedDues.size - onTime
        val reliabilityScore = if (completedDues.isNotEmpty()) onTime.toFloat() / completedDues.size else 0f

        val monthsActive = ((System.currentTimeMillis() - entity.createdAt) / (30L * 24 * 60 * 60 * 1000)).coerceAtLeast(1)
        val monthlyAvg = effectiveIncome / monthsActive

        val topCats = transactions.filter { it.type == "Income" }
            .groupBy { it.category }
            .mapValues { (_, txns) -> txns.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
            .take(3)
            .map { it.key to it.value }

        val lastActivity = maxOf(
            transactions.maxOfOrNull { it.date } ?: 0L,
            workLogs.maxOfOrNull { it.date } ?: 0L,
            dues.maxOfOrNull { it.dueDate } ?: 0L
        )

        return MemberAnalytics(
            memberSince = entity.createdAt,
            totalTransactions = transactions.size,
            totalIncome = effectiveIncome,
            totalExpense = totalExpense,
            totalProjects = workLogs.size,
            completedProjects = completedProjects,
            avgProjectValue = avgProjectValue,
            totalDues = dues.size,
            onTimeDuePayments = onTime,
            lateDuePayments = late,
            avgPaymentDelayDays = 0,
            paymentReliabilityScore = reliabilityScore,
            lastActivityDate = lastActivity,
            monthlyAvgIncome = monthlyAvg,
            topCategories = topCats
        )
    }
}
