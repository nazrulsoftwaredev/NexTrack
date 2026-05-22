package com.nazrul.nextrack.features.wallet.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.features.wallet.data.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class WalletTransactionsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val walletId: Long = checkNotNull(savedStateHandle["walletId"])

    private val _filter = MutableStateFlow(WalletFilter(walletIds = setOf(walletId)))
    val filter = _filter.asStateFlow()

    val walletName: StateFlow<String> = flow {
        val wallet = walletRepository.getWalletById(walletId)
        emit(wallet?.name ?: "Transactions")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Transactions")

    private var currentPagingSource: PagingSource<Int, Transaction>? = null

    val transactions: Flow<PagingData<TransactionUiModel>> = Pager(
        config = PagingConfig(pageSize = 50, prefetchDistance = 15, enablePlaceholders = false, initialLoadSize = 80),
        pagingSourceFactory = {
            val f = _filter.value
            Timber.d("Creating PagingSource | viewType=%s, sort=%s, startDate=%s, endDate=%s",
                f.viewType, f.sortType, f.startDate, f.endDate)

            val (sortBy, sortOrder) = when (f.sortType) {
                WalletSortType.NEWEST -> "DATE" to "DESC"
                WalletSortType.OLDEST -> "DATE" to "ASC"
                WalletSortType.HIGHEST_AMOUNT -> "AMOUNT" to "DESC"
                WalletSortType.LOWEST_AMOUNT -> "AMOUNT" to "ASC"
            }

            transactionRepository.getTransactionsFilteredPaged(
                walletIds = f.walletIds.toList(),
                categories = when (f.viewType) {
                    TransactionViewType.TRANSFER -> listOf("Transfer In", "Transfer Out")
                    else -> f.categories.toList().takeIf { it.isNotEmpty() }
                },
                query = f.query.takeIf { it.isNotBlank() },
                startDate = f.startDate,
                endDate = f.endDate,
                minAmount = f.minAmount,
                maxAmount = f.maxAmount,
                types = when (f.viewType) {
                    TransactionViewType.ALL -> null
                    TransactionViewType.INCOME -> listOf("Income")
                    TransactionViewType.EXPENSE -> listOf("Expense")
                    TransactionViewType.TRANSFER -> null
                },
                sortBy = sortBy,
                sortOrder = sortOrder
            ).also { currentPagingSource = it }
        }
    ).flow.map { pagingData ->
        pagingData.map<Transaction, TransactionUiModel> { TransactionUiModel.TransactionItem(it) }
    }.cachedIn(viewModelScope)

    init {
        Timber.d("WalletTransactionsViewModel init | walletId=%d", walletId)
        viewModelScope.launch {
            _filter.drop(1).collect { f ->
                Timber.d("Filter changed | viewType=%s, sort=%s, startDate=%s, endDate=%s", f.viewType, f.sortType, f.startDate, f.endDate)
                currentPagingSource?.invalidate()
            }
        }
    }

    fun applyFilter(newFilter: WalletFilter) {
        val adjustedEnd = newFilter.endDate?.let {
            Calendar.getInstance().apply {
                timeInMillis = it
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        Timber.d("applyFilter | viewType=%s, sort=%s", newFilter.viewType, newFilter.sortType)
        _filter.value = newFilter.copy(walletIds = setOf(walletId), endDate = adjustedEnd)
    }

    fun updateViewType(viewType: TransactionViewType) {
        Timber.d("updateViewType | %s", viewType)
        _filter.update { it.copy(viewType = viewType) }
    }

    fun updateSortType(sortType: WalletSortType) {
        Timber.d("updateSortType | %s", sortType)
        _filter.update { it.copy(sortType = sortType) }
    }

    fun updateDateRange(start: Long?, end: Long?) {
        Timber.d("updateDateRange | start=%s, end=%s", start, end)
        val adjustedEnd = end?.let {
            Calendar.getInstance().apply {
                timeInMillis = it
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        _filter.update { it.copy(startDate = start, endDate = adjustedEnd) }
    }

    fun clearFilters() {
        Timber.d("clearFilters")
        _filter.value = WalletFilter(walletIds = setOf(walletId))
    }
}
