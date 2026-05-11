package com.nazrul.nextrack.features.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.usecase.timeline.GetTimelineEntriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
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
    private val getTimelineEntriesUseCase: GetTimelineEntriesUseCase
) : ViewModel() {

    private val _entries = MutableStateFlow<List<TimelineEntry>>(emptyList())

    private val _selectedFilter = MutableStateFlow(TimelineFilter.ALL)
    val selectedFilter: StateFlow<TimelineFilter> = _selectedFilter.asStateFlow()

    private val _selectedDateRange = MutableStateFlow(DateRange.MONTH)
    val selectedDateRange: StateFlow<DateRange> = _selectedDateRange.asStateFlow()

    private val _customDateMillis = MutableStateFlow<Long?>(null)
    val customDateMillis: StateFlow<Long?> = _customDateMillis.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val daysWithData: StateFlow<Set<Int>> = _entries
        .map { entries ->
            entries.asSequence()
                .map { it.timestamp.toDayKey() }
                .toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val filteredEntries = combine(
        _entries,
        _selectedFilter,
        _selectedDateRange,
        _customDateMillis
    ) { entries, filter, dateRange, customDateMillis ->
        val (startTime, endTime) = getRangeTimestamps(dateRange, customDateMillis)

        entries.filter { entry ->
            val inDateRange = when (dateRange) {
                DateRange.ALL -> true
                else -> entry.timestamp in startTime..endTime
            }
            val inTypeFilter = when (filter) {
                TimelineFilter.ALL -> true
                TimelineFilter.TRANSACTIONS -> entry.type == "TRANSACTION"
                TimelineFilter.WORK -> entry.type == "WORK"
                TimelineFilter.DUES -> entry.type == "DUE"
                TimelineFilter.TRANSFERS -> entry.type == "TRANSFER_IN" || entry.type == "TRANSFER_OUT"
            }
            inDateRange && inTypeFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadEntries()
    }

    private fun loadEntries() {
        _isLoading.value = true
        viewModelScope.launch {
            getTimelineEntriesUseCase().collect {
                _entries.value = it
                _isLoading.value = false
            }
        }
    }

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

private fun Long.toDayKey(): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = this@toDayKey }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return (y * 10000) + (m * 100) + d
}

private fun getStartEndOfDay(baseMillis: Long): Pair<Long, Long> {
    val start = Calendar.getInstance().apply {
        timeInMillis = baseMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val end = Calendar.getInstance().apply {
        timeInMillis = start
        add(Calendar.DAY_OF_YEAR, 1)
        add(Calendar.MILLISECOND, -1)
    }.timeInMillis
    return start to end
}
