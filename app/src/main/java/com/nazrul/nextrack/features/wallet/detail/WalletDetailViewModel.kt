package com.nazrul.nextrack.features.wallet.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WalletAnalytics
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.features.wallet.data.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.features.wallet.data.TimelineUtils
import java.util.Calendar
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator

@HiltViewModel
class WalletDetailViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    savedStateHandle: SavedStateHandle,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    private val walletId: Long = checkNotNull(savedStateHandle["walletId"])

    private val _filter = MutableStateFlow(WalletFilter(walletIds = setOf(walletId)))
    val filter = _filter.asStateFlow()

    private val _collapsedHeaders = MutableStateFlow<Set<String>>(emptySet())
    val collapsedHeaders = _collapsedHeaders.asStateFlow()

    val wallet: StateFlow<Wallet?> = walletRepository.getAllWallets()
        .map { wallets -> wallets.find { it.id == walletId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val monthlySummaries = transactionRepository.getMonthlySummaries(walletId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTransactions = transactionRepository.getTransactionsByWallet(walletId, limit = 5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val analytics: StateFlow<WalletAnalytics> = _filter.flatMapLatest { filter ->
        val walletCreatedAt = wallet.value?.createdAt?.takeIf { it > 0 }
        transactionRepository.getWalletAnalytics(
            walletId = walletId,
            startDate = filter.startDate ?: walletCreatedAt,
            endDate = filter.endDate
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WalletAnalytics())

    private var currentPagingSource: PagingSource<Int, Transaction>? = null

    val transactions: Flow<PagingData<TransactionUiModel>> = Pager(
        config = PagingConfig(
            pageSize = 50,
            prefetchDistance = 15,
            enablePlaceholders = false,
            initialLoadSize = 80
        ),
        pagingSourceFactory = {
            val filter = _filter.value
            val (sortBy, sortOrder) = when (filter.sortType) {
                WalletSortType.NEWEST -> "DATE" to "DESC"
                WalletSortType.OLDEST -> "DATE" to "ASC"
                WalletSortType.HIGHEST_AMOUNT -> "AMOUNT" to "DESC"
                WalletSortType.LOWEST_AMOUNT -> "AMOUNT" to "ASC"
            }
            val walletCreatedAt = wallet.value?.createdAt?.takeIf { it > 0 }

            transactionRepository.getTransactionsFilteredPaged(
                walletIds = filter.walletIds.toList(),
                categories = when (filter.viewType) {
                    TransactionViewType.TRANSFER -> listOf("Transfer In", "Transfer Out")
                    else -> filter.categories.toList().takeIf { it.isNotEmpty() }
                },
                query = filter.query.takeIf { it.isNotBlank() },
                startDate = filter.startDate ?: walletCreatedAt,
                endDate = filter.endDate,
                minAmount = filter.minAmount,
                maxAmount = filter.maxAmount,
                types = when (filter.viewType) {
                    TransactionViewType.ALL -> null
                    TransactionViewType.INCOME -> listOf("Income")
                    TransactionViewType.EXPENSE -> listOf("Expense")
                    TransactionViewType.TRANSFER -> null
                },
                sortBy = sortBy,
                sortOrder = sortOrder
            ).also { currentPagingSource = it }
        }
    ).flow.map { pagingData: PagingData<Transaction> ->
        val filter = _filter.value
        val mappedData: PagingData<TransactionUiModel> = pagingData.map { txn ->
            TransactionUiModel.TransactionItem(txn)
        }

        if (filter.sortType == WalletSortType.NEWEST || filter.sortType == WalletSortType.OLDEST) {
            mappedData.insertSeparators { before: TransactionUiModel?, after: TransactionUiModel? ->
                if (after == null || after !is TransactionUiModel.TransactionItem) return@insertSeparators null

                val afterMonthYear = TimelineUtils.getMonthYear(after.transaction.date)
                val beforeMonthYear = if (before is TransactionUiModel.TransactionItem) {
                    TimelineUtils.getMonthYear(before.transaction.date)
                } else null

                if (afterMonthYear != beforeMonthYear) {
                    val summary = monthlySummaries.value.find { it.monthYear == afterMonthYear }
                    TransactionUiModel.Header(
                        title = TimelineUtils.getGroupTitle(after.transaction.date),
                        count = summary?.count ?: 0,
                        totalAmount = summary?.netAmount ?: 0.0
                    )
                } else {
                    null
                }
            }
        } else {
            mappedData
        }
    }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch { syncOrchestrator.syncWallets() }
        // Invalidate PagingSource when filter changes to reload with new params
        viewModelScope.launch {
            _filter.drop(1).collect {
                currentPagingSource?.invalidate()
            }
        }
    }

    fun updateSortType(sortType: WalletSortType) {
        _filter.update { it.copy(sortType = sortType) }
    }

    fun updateViewType(viewType: TransactionViewType) {
        _filter.update { it.copy(viewType = viewType) }
    }

    fun updateSearch(query: String) {
        _filter.update { it.copy(query = query) }
    }

    fun applyFilter(newFilter: WalletFilter) {
        val adjustedEnd = newFilter.endDate?.let {
            Calendar.getInstance().apply {
                timeInMillis = it
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        _filter.value = newFilter.copy(walletIds = setOf(walletId), endDate = adjustedEnd)
    }

    fun clearFilters() {
        _filter.value = WalletFilter(walletIds = setOf(walletId))
    }

    fun updateStartDate(start: Long?) {
        _filter.update { it.copy(startDate = start) }
    }

    fun updateEndDate(end: Long?) {
        // Ensure end of day
        val finalEnd = end?.let {
            Calendar.getInstance().apply {
                timeInMillis = it
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        _filter.update { it.copy(endDate = finalEnd) }
    }

    fun toggleHeaderCollapse(headerTitle: String) {
        _collapsedHeaders.update { 
            if (it.contains(headerTitle)) it - headerTitle else it + headerTitle
        }
    }

    fun updateWallet(wallet: Wallet) {
        viewModelScope.launch {
            walletRepository.updateWallet(wallet)
        }
    }

    fun deleteWallet(wallet: Wallet, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val hasTxn = transactionRepository.getTransactionsByWallet(wallet.id, limit = 1).first().isNotEmpty()
            if (hasTxn) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Cannot delete wallet with transactions")
            } else {
                walletRepository.deleteWallet(wallet)
                com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Wallet deleted")
                onSuccess()
            }
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                transactionRepository.deleteTransaction(transaction)
                com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Transaction deleted")
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Delete failed: ${e.message}")
            }
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch {
            transactionRepository.updateTransaction(transaction)
            com.nazrul.nextrack.core.ui.components.ToastChannel.success("Transaction updated")
        }
    }
}

sealed class TransactionUiModel {
    data class TransactionItem(val transaction: Transaction) : TransactionUiModel()
    data class Header(val title: String, val count: Int, val totalAmount: Double) : TransactionUiModel()
}
