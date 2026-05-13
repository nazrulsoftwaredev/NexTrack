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

enum class TimelineFilter {
    ALL, TRANSACTIONS, WORK, DUES, TRANSFERS
}

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val timelineRepository: TimelineRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(TimelineFilter.ALL)
    val selectedFilter: StateFlow<TimelineFilter> = _selectedFilter.asStateFlow()

    private val _startDate = MutableStateFlow<Long?>(null)
    val startDate: StateFlow<Long?> = _startDate.asStateFlow()

    private val _endDate = MutableStateFlow<Long?>(null)
    val endDate: StateFlow<Long?> = _endDate.asStateFlow()

    val daysWithData: StateFlow<Set<Int>> = timelineRepository.getDaysWithData()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private data class FilterParams(val type: String?, val startTime: Long?, val endTime: Long?)

    private val filterParams: Flow<FilterParams> = combine(
        _selectedFilter,
        _startDate,
        _endDate
    ) { filter, start, end ->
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
        
        FilterParams(type, start, finalEnd)
    }

    @OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
    val pagedEntries: Flow<PagingData<TimelineEntry>> = filterParams
        .debounce(300)
        .flatMapLatest { params ->
            timelineRepository.getTimelineEntriesPaged(params.type, params.startTime, params.endTime)
        }
        .cachedIn(viewModelScope)

    fun setFilter(filter: TimelineFilter) {
        _selectedFilter.value = filter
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
