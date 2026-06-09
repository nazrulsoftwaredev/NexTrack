package com.nazrul.nextrack.features.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.util.Calendar
import javax.inject.Inject
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

enum class TimelineFilter {
    ALL, TRANSACTIONS, WORK, DUES, TRANSFERS
}

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val timelineRepository: TimelineRepository,
    private val transactionRepository: TransactionRepository,
    private val syncOrchestrator: SyncOrchestrator,
) : ViewModel() {

    init {
        viewModelScope.launch { syncOrchestrator.syncTimeline() }
    }

    suspend fun getTransactionById(id: Long): Transaction? {
        return transactionRepository.getTransactionById(id)
    }

    private val _selectedFilter = MutableStateFlow(TimelineFilter.ALL)
    val selectedFilter: StateFlow<TimelineFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _startDate = MutableStateFlow<Long?>(null)
    val startDate: StateFlow<Long?> = _startDate.asStateFlow()

    private val _endDate = MutableStateFlow<Long?>(null)
    val endDate: StateFlow<Long?> = _endDate.asStateFlow()

    val daysWithData: StateFlow<Set<Int>> = timelineRepository.getDaysWithData()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private data class FilterParams(val type: String?, val startTime: Long?, val endTime: Long?, val search: String?)

    private val filterParams: Flow<FilterParams> = combine(
        _selectedFilter,
        _searchQuery,
        _startDate,
        _endDate
    ) { filter, search, start, end ->
        val type = when (filter) {
            TimelineFilter.ALL -> null
            TimelineFilter.TRANSACTIONS -> "TRANSACTION"
            TimelineFilter.WORK -> "WORK"
            TimelineFilter.DUES -> "DUE"
            TimelineFilter.TRANSFERS -> "TRANSFER"
        }
        
        // Ensure end time is end of day
        val finalEnd = end?.let {
            Calendar.getInstance().apply {
                timeInMillis = it
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        
        FilterParams(type, start, finalEnd, search.takeIf { it.isNotBlank() })
    }

    @OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
    val pagedEntries: Flow<PagingData<TimelineEntry>> = filterParams
        .debounce(300)
        .flatMapLatest { params ->
            timelineRepository.getTimelineEntriesPaged(params.type, params.startTime, params.endTime, params.search)
        }
        .cachedIn(viewModelScope)

    fun applyFilter(filter: TimelineFilter, start: Long?, end: Long?) {
        _selectedFilter.value = filter
        _startDate.value = start
        _endDate.value = end
    }

    fun setFilter(filter: TimelineFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStartDate(dateMillis: Long?) {
        _startDate.value = dateMillis
    }

    fun setEndDate(dateMillis: Long?) {
        _endDate.value = dateMillis
    }
    
    fun clearDateRange() {
        _startDate.value = null
        _endDate.value = null
    }
}
