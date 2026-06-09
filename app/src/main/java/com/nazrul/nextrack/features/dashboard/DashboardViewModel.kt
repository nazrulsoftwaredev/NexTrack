package com.nazrul.nextrack.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.DashboardSummary
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueItem
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.PayableSubType
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.ItemRepository
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.notification.NotificationHelper
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val getGoalsUseCase: GetGoalsUseCase,
    private val dueRepository: DueRepository,
    private val transactionRepository: TransactionRepository,
    private val workLogRepository: WorkLogRepository,
    private val timelineRepository: TimelineRepository,
    private val itemRepository: ItemRepository,
    private val settingsRepository: SettingsRepository,
    private val networkRepository: NetworkRepository,
    private val notificationHelper: NotificationHelper,
    private val syncOrchestrator: SyncOrchestrator
) : ViewModel() {

    private val timeWindow = createTimeWindow()

    private val refreshingState = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = refreshingState

    private val initialLoadingState = MutableStateFlow(true)

    init {
        syncDashboard()
        completeInitialLoading()
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        getWalletsUseCase(),
        getGoalsUseCase(),
        dueRepository.getPendingReceivableTotal(),
        dueRepository.getPendingPayableTotal(),
        transactionRepository.getRecentTransactions(MAX_RECENT_TRANSACTIONS),
        transactionRepository.getDashboardSummary(
            timeWindow.startOfMonth,
            timeWindow.endOfMonth
        ),
        workLogRepository.getWorkLogsByDateRange(
            timeWindow.startOfToday,
            timeWindow.endOfWeek
        ),
        timelineRepository.getRecentTimelineEntries(MAX_TIMELINE_ENTRIES),
        itemRepository.getAllItems(),
        initialLoadingState
    ) { values ->

        val wallets = values[0] as List<Wallet>
        val goals = values[1] as List<Goal>
        val receivables = values[2] as Double
        val payables = values[3] as Double
        val transactions = values[4] as List<Transaction>
        val summary = values[5] as DashboardSummary
        val workLogs = values[6] as List<WorkLog>
        val timeline = values[7] as List<TimelineEntry>
        val items = values[8] as List<com.nazrul.nextrack.core.domain.model.Item>
        val isInitialLoading = values[9] as Boolean

        buildDashboardUiState(
            wallets = wallets,
            goals = goals,
            receivables = receivables,
            payables = payables,
            transactions = transactions,
            summary = summary,
            workLogs = workLogs,
            timeline = timeline,
            items = items,
            isInitialLoading = isInitialLoading
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
            initialValue = DashboardUiState()
        )

    fun refresh() {

        if (refreshingState.value) return

        viewModelScope.launch {

            refreshingState.update { true }

            runCatching {

                syncOrchestrator.forceSync(
                    setOf(
                        "wallets",
                        "network_entities",
                        "work_logs",
                        "goals",
                        "timeline"
                    )
                )

                delay(REFRESH_DELAY)

            }.onFailure {
                it.printStackTrace()
            }

            refreshingState.update { false }
        }
    }

    fun addTransaction(
        walletId: Long,
        amount: Double,
        type: String,
        category: String,
        note: String
    ) {
        viewModelScope.launch {
            transactionRepository.insertTransaction(
                Transaction(
                    walletId = walletId,
                    amount = amount,
                    type = type,
                    category = category,
                    note = note,
                    date = System.currentTimeMillis()
                )
            )
            refresh()
        }
    }

    fun addQuickDue() {
        viewModelScope.launch {
            val settingsVal = settingsRepository.getSettings().first()
            val storeId = settingsVal.quickDueStoreId
            val itemName = settingsVal.quickDueItemName
            val itemPrice = settingsVal.quickDueItemPrice

            if (storeId <= 0L || itemName.isBlank() || itemPrice <= 0.0) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please configure Quick Due in Settings first.")
                return@launch
            }

            val contact = networkRepository.getEntityById(storeId)
            if (contact == null) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Selected Quick Due Store not found.")
                return@launch
            }

            try {
                // Find if there is an active (Pending) Store Due for this contact
                val dues = dueRepository.getDuesByClient(storeId).first()
                val activeStoreDue = dues.find {
                    it.type == DueType.Payable &&
                            it.subType == PayableSubType.Store &&
                            it.status == "Pending"
                }

                val dueId = if (activeStoreDue != null) {
                    activeStoreDue.id
                } else {
                    // Create a new Store Due
                    dueRepository.insertDue(
                        Due(
                            networkEntityId = storeId,
                            type = DueType.Payable,
                            subType = PayableSubType.Store,
                            totalAmount = 0.0,
                            dueDate = System.currentTimeMillis(),
                            status = "Pending",
                            notes = "Quick Due Store"
                        )
                    )
                }

                // Add the item
                dueRepository.insertDueItem(
                    DueItem(
                        dueId = dueId,
                        name = itemName,
                        quantity = 1.0,
                        unitPrice = itemPrice,
                        addedAt = System.currentTimeMillis()
                    )
                )

                // Update the Due's totalAmount
                val dueToUpdate = dueRepository.getDueByIdAsync(dueId)
                if (dueToUpdate != null) {
                    dueRepository.updateDue(dueToUpdate.copy(totalAmount = dueToUpdate.totalAmount + itemPrice))
                }

                // Show Toast success
                com.nazrul.nextrack.core.ui.components.ToastChannel.success("Quick Due added: $itemName (৳$itemPrice)")

                // Show instant system notification
                notificationHelper.showNotification(
                    title = "Quick Due Added",
                    content = "Added $itemName (৳$itemPrice) to ${contact.name}"
                )

                refresh()
            } catch (e: android.database.sqlite.SQLiteFullException) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Device storage is full. Please free up space.")
            } catch (e: Exception) {
                e.printStackTrace()
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Failed to add quick due")
            }
        }
    }

    private fun syncDashboard() {

        viewModelScope.launch {

            runCatching {
                syncOrchestrator.syncDashboard()
            }.onFailure {
                it.printStackTrace()
            }
        }
    }

    private fun completeInitialLoading() {

        viewModelScope.launch {

            delay(INITIAL_LOADING_DELAY)

            initialLoadingState.update { false }
        }
    }

    private fun buildDashboardUiState(
        wallets: List<Wallet>,
        goals: List<Goal>,
        receivables: Double,
        payables: Double,
        transactions: List<Transaction>,
        summary: DashboardSummary,
        workLogs: List<WorkLog>,
        timeline: List<TimelineEntry>,
        items: List<com.nazrul.nextrack.core.domain.model.Item>,
        isInitialLoading: Boolean
    ): DashboardUiState {

        val filteredWallets = wallets.filter {
            it.type == WALLET_TYPE_PHYSICAL ||
                    it.type == WALLET_TYPE_MOBILE
        }

        val activeGoals = goals
            .filterNot { it.isCompleted }
            .take(MAX_ACTIVE_GOALS)

        val upcomingWork = workLogs
            .filter { it.status == STATUS_SCHEDULED }
            .take(MAX_UPCOMING_WORKS)

        val totalBalance = filteredWallets.sumOf { it.balance }

        val netMonthly = summary.income - summary.expense

        val savingsRate = if (summary.income > 0) {
            (netMonthly / summary.income)
                .coerceIn(0.0, 1.0)
                .toFloat()
        } else {
            0f
        }

        val isEmpty = wallets.isEmpty() &&
                transactions.isEmpty() &&
                goals.isEmpty() &&
                workLogs.isEmpty()

        return DashboardUiState(
            totalBalance = totalBalance,
            pendingReceivables = receivables,
            pendingPayables = payables,
            monthlyIncome = summary.income,
            monthlyExpense = summary.expense,
            netMonthly = netMonthly,
            savingsRate = savingsRate,
            todayWorkCount = workLogs.count {
                it.status == STATUS_SCHEDULED ||
                        it.status == STATUS_ONGOING
            },
            recentTransactions = transactions,
            recentTimeline = timeline,
            upcomingWork = upcomingWork,
            weeklyWorkLogs = workLogs.filter { it.status != "Cancelled" },
            wallets = wallets,
            activeGoals = activeGoals,
            items = items,
            isLoading = isInitialLoading && isEmpty
        )
    }

    private fun createTimeWindow(): TimeWindow {

        val today = Calendar.getInstance().apply {

            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val monthStart = Calendar.getInstance().apply {

            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startOfToday = today.timeInMillis
        val startOfMonth = monthStart.timeInMillis

        val endOfMonth = Calendar.getInstance().apply {

            timeInMillis = startOfMonth
            add(Calendar.MONTH, 1)

        }.timeInMillis

        val endOfWeek = Calendar.getInstance().apply {

            timeInMillis = startOfToday
            add(Calendar.DAY_OF_YEAR, 7)

        }.timeInMillis

        return TimeWindow(
            startOfMonth = startOfMonth,
            endOfMonth = endOfMonth,
            startOfToday = startOfToday,
            endOfWeek = endOfWeek
        )
    }

    private data class TimeWindow(
        val startOfMonth: Long,
        val endOfMonth: Long,
        val startOfToday: Long,
        val endOfWeek: Long
    )

    companion object {

        private const val MAX_RECENT_TRANSACTIONS = 5
        private const val MAX_TIMELINE_ENTRIES = 5
        private const val MAX_ACTIVE_GOALS = 3
        private const val MAX_UPCOMING_WORKS = 3

        private const val WALLET_TYPE_PHYSICAL = "Physical"
        private const val WALLET_TYPE_MOBILE = "Mobile Banking"

        private const val STATUS_SCHEDULED = "Scheduled"
        private const val STATUS_ONGOING = "Ongoing"

        private const val STOP_TIMEOUT = 5_000L
        private const val REFRESH_DELAY = 300L
        private const val INITIAL_LOADING_DELAY = 500L
    }
}