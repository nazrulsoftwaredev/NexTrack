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

@HiltViewModel
class WalletDetailViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val walletId: Long = checkNotNull(savedStateHandle["walletId"])

    private val _filter = MutableStateFlow(WalletFilter(walletIds = setOf(walletId)))
    val filter = _filter.asStateFlow()

    private val _collapsedHeaders = MutableStateFlow<Set<String>>(emptySet())
    val collapsedHeaders = _collapsedHeaders.asStateFlow()

    val wallet = flow {
        emit(walletRepository.getWalletById(walletId))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val monthlySummaries = transactionRepository.getMonthlySummaries(walletId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val analytics: StateFlow<WalletAnalytics> = _filter.flatMapLatest { filter ->
        transactionRepository.getWalletAnalytics(
            walletId = walletId,
            startDate = filter.dateRange?.start,
            endDate = filter.dateRange?.end
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WalletAnalytics())

    @OptIn(ExperimentalCoroutinesApi::class)
    val transactions: Flow<PagingData<TransactionUiModel>> = _filter.flatMapLatest { filter ->
        val (sortBy, sortOrder) = when (filter.sortType) {
            WalletSortType.NEWEST -> "DATE" to "DESC"
            WalletSortType.OLDEST -> "DATE" to "ASC"
            WalletSortType.HIGHEST_AMOUNT -> "AMOUNT" to "DESC"
            WalletSortType.LOWEST_AMOUNT -> "AMOUNT" to "ASC"
        }

        val pager = Pager(
            config = PagingConfig(
                pageSize = 50,
                prefetchDistance = 15,
                enablePlaceholders = false,
                initialLoadSize = 80
            ),
            pagingSourceFactory = {
                transactionRepository.getTransactionsFilteredPaged(
                    walletIds = filter.walletIds.toList(),
                    categories = filter.categories.toList().takeIf { it.isNotEmpty() },
                    query = filter.query.takeIf { it.isNotBlank() },
                    startDate = filter.dateRange?.start,
                    endDate = filter.dateRange?.end,
                    minAmount = filter.minAmount,
                    maxAmount = filter.maxAmount,
                    types = when (filter.viewType) {
                        TransactionViewType.ALL -> null
                        TransactionViewType.INCOME -> listOf("Income")
                        TransactionViewType.EXPENSE -> listOf("Expense")
                        TransactionViewType.TRANSFER -> listOf("Transfer")
                    },
                    sortBy = sortBy,
                    sortOrder = sortOrder
                )
            }
        )

        pager.flow.map { pagingData: PagingData<Transaction> ->
            val mappedData: PagingData<TransactionUiModel> = pagingData.map { txn -> 
                TransactionUiModel.TransactionItem(txn) 
            }
            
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
        }
    }.cachedIn(viewModelScope)

    fun updateSortType(sortType: WalletSortType) {
        _filter.update { it.copy(sortType = sortType) }
    }

    fun updateViewType(viewType: TransactionViewType) {
        _filter.update { it.copy(viewType = viewType) }
    }

    fun updateDateRange(dateRange: DateRange?) {
        _filter.update { it.copy(dateRange = dateRange) }
    }

    fun toggleHeaderCollapse(headerTitle: String) {
        _collapsedHeaders.update { 
            if (it.contains(headerTitle)) it - headerTitle else it + headerTitle
        }
    }

    fun deleteWallet(wallet: Wallet) {
        viewModelScope.launch {
            walletRepository.deleteWallet(wallet)
        }
    }
}

sealed class TransactionUiModel {
    data class TransactionItem(val transaction: Transaction) : TransactionUiModel()
    data class Header(val title: String, val count: Int, val totalAmount: Double) : TransactionUiModel()
}
