package com.nazrul.nextrack.features.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.usecase.timeline.GetTimelineEntriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val getTimelineEntriesUseCase: GetTimelineEntriesUseCase
) : ViewModel() {

    private val _entries = MutableStateFlow<List<TimelineEntry>>(emptyList())
    
    private val _selectedFilter = MutableStateFlow(TimelineFilter.ALL)
    val selectedFilter: StateFlow<TimelineFilter> = _selectedFilter.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val filteredEntries = combine(_entries, _selectedFilter) { entries, filter ->
        when (filter) {
            TimelineFilter.ALL -> entries
            TimelineFilter.TRANSACTIONS -> entries.filter { it.type == "TRANSACTION" }
            TimelineFilter.WORK -> entries.filter { it.type == "WORK" }
            TimelineFilter.DUES -> entries.filter { it.type == "DUE" }
            TimelineFilter.TRANSFERS -> entries.filter { it.type == "TRANSFER_IN" || it.type == "TRANSFER_OUT" }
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
}

enum class TimelineFilter {
    ALL, TRANSACTIONS, WORK, DUES, TRANSFERS
}
