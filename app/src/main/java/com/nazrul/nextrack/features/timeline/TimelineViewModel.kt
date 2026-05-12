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

enum class DateRange {
    WEEK, MONTH, QUARTER, YEAR, ALL, CUSTOM
}

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val timelineRepository: TimelineRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(TimelineFilter.ALL)
    val selectedFilter: StateFlow<TimelineFilter> = _selectedFilter.asStateFlow()

    private val _selectedDateRange = MutableStateFlow(DateRange.MONTH)
    val selectedDateRange: StateFlow<DateRange> = _selectedDateRange.asStateFlow()

    private val _customDateMillis = MutableStateFlow<Long?>(null)
    val customDateMillis: StateFlow<Long?> = _customDateMillis.asStateFlow()

    val daysWithData: StateFlow<Set<Int>> = timelineRepository.getDaysWithData()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private data class FilterParams(val type: String?, val startTime: Long?, val endTime: Long?)

    private val filterParams: Flow<FilterParams> = combine(
        _selectedFilter,
        _selectedDateRange,
        _customDateMillis
    ) { filter, dateRange, customDate ->
        val type = when (filter) {
            TimelineFilter.ALL -> null
            TimelineFilter.TRANSACTIONS -> "TRANSACTION"
            TimelineFilter.WORK -> "WORK"
            TimelineFilter.DUES -> "DUE"
            TimelineFilter.TRANSFERS -> "TRANSFER"
        }
        val (start, end) = getRangeTimestamps(dateRange, customDate)
        FilterParams(type, if (dateRange == DateRange.ALL) null else start, if (dateRange == DateRange.ALL) null else end)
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

    fun setDateRange(range: DateRange) {
        _selectedDateRange.value = range
    }

    fun setCustomDate(dateMillis: Long) {
        _customDateMillis.value = dateMillis
        _selectedDateRange.value = DateRange.CUSTOM
    }

    private fun getRangeTimestamps(range: DateRange, customDateMillis: Long?): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        when (range) {
            DateRange.WEEK -> cal.add(Calendar.DAY_OF_YEAR, -7)
            DateRange.MONTH -> cal.add(Calendar.MONTH, -1)
            DateRange.QUARTER -> cal.add(Calendar.MONTH, -3)
            DateRange.YEAR -> cal.add(Calendar.YEAR, -1)
            DateRange.CUSTOM -> {
                val base = customDateMillis ?: end
                return getStartEndOfDay(base)
            }
            DateRange.ALL -> return Pair(0L, end)
        }
        return Pair(cal.timeInMillis, end)
    }
}

private fun getStartEndOfDay(baseMillis: Long): Pair<Long, Long> {
    val start = Calendar.getInstance().apply {
        timeInMillis = baseMillis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val end = Calendar.getInstance().apply {
        timeInMillis = start
        add(Calendar.DAY_OF_YEAR, 1)
        add(Calendar.MILLISECOND, -1)
    }.timeInMillis
    return start to end
}
