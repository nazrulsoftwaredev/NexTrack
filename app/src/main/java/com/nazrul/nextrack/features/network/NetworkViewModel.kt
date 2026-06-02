package com.nazrul.nextrack.features.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import com.nazrul.nextrack.core.domain.model.NetworkCardUiModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.NetworkMemberUiModel
import com.nazrul.nextrack.core.domain.usecase.network.AddNetworkEntityUseCase
import com.nazrul.nextrack.core.data.helper.ContactHelper
import com.nazrul.nextrack.core.data.helper.DeviceContact
import com.nazrul.nextrack.core.data.helper.FullContactDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

sealed interface NetworkUiState {
    object Loading : NetworkUiState
    data class Success(
        val recentMembers: List<NetworkMemberUiModel>,
        val activeMembers: List<NetworkMemberUiModel>,
        val topMembers: List<NetworkMemberUiModel>,
        val recentCards: List<NetworkCardUiModel> = emptyList(),
        val activeCards: List<NetworkCardUiModel> = emptyList(),
        val topCards: List<NetworkCardUiModel> = emptyList(),
        val totalBalance: Double,
        val totalReceivable: Double,
        val totalPayable: Double,
        val totalContactCount: Int,
        val activeDueCount: Int,
    ) : NetworkUiState
    data class Error(val message: String) : NetworkUiState
}

@HiltViewModel
class NetworkViewModel @Inject constructor(
    private val addNetworkEntityUseCase: AddNetworkEntityUseCase,
    private val networkRepository: com.nazrul.nextrack.core.domain.repository.NetworkRepository,
    private val syncOrchestrator: SyncOrchestrator,
    private val contactHelper: ContactHelper
) : ViewModel() {

    private val _contactSuggestions = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contactSuggestions: StateFlow<List<DeviceContact>> = _contactSuggestions.asStateFlow()

    fun searchDeviceContacts(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val results = contactHelper.queryContacts(query)
            _contactSuggestions.value = results
        }
    }

    fun clearDeviceContactSuggestions() {
        _contactSuggestions.value = emptyList()
    }

    suspend fun getFullContactDetails(contactId: Long): FullContactDetails = withContext(Dispatchers.IO) {
        contactHelper.getFullContactDetails(contactId)
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _categoryFilter = MutableStateFlow<String?>(null)
    val categoryFilter: StateFlow<String?> = _categoryFilter.asStateFlow()

    private val _dueStatusFilter = MutableStateFlow<String?>(null)
    val dueStatusFilter: StateFlow<String?> = _dueStatusFilter.asStateFlow()

    private val _reliabilityFilter = MutableStateFlow<String?>(null)
    val reliabilityFilter: StateFlow<String?> = _reliabilityFilter.asStateFlow()

    private val _sortBy = MutableStateFlow("A to Z")
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredEntities: StateFlow<List<NetworkEntity>> = combine(
        networkRepository.getAllEntities(),
        _searchQuery,
        _categoryFilter,
        _reliabilityFilter,
        _sortBy
    ) { list, query, category, reliability, sort ->
        var result = list

        // 1. Search Query
        if (query.isNotBlank()) {
            result = result.filter {
                it.name.contains(query, true) ||
                        it.phone.contains(query, true) ||
                        (it.jobTitle?.contains(query, true) ?: false) ||
                        (it.companyName?.contains(query, true) ?: false)
            }
        }

        // 2. Category Filter
        if (category != null) {
            result = result.filter { it.relationshipType == category }
        }

        // 3. Reliability Filter
        if (reliability != null) {
            result = result.filter {
                val rating = when {
                    it.interactionCount >= 8 || it.trustScore >= 0.8f -> "High"
                    it.interactionCount >= 4 || it.trustScore >= 0.5f -> "Medium"
                    else -> "Low"
                }
                rating == reliability
            }
        }

        // 4. Sorting (A to Z by default)
        result = when (sort) {
            "Z to A" -> result.sortedByDescending { it.name.lowercase() }
            "Newest" -> result.sortedByDescending { it.createdAt }
            else -> result.sortedBy { it.name.lowercase() }
        }

        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dynamic categories from actual contacts
    val availableCategories: StateFlow<List<String>> = networkRepository.getAllEntities()
        .map { entities -> entities.map { it.relationshipType }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _refreshTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch { syncOrchestrator.syncNetwork() }
        // Auto-refresh paged data when contact count changes (covers add/delete from any screen)
        viewModelScope.launch {
            networkRepository.getTotalContactCount().drop(1).collect { _refreshTrigger.value++ }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val membersPaged: Flow<PagingData<NetworkCardUiModel>> = combine(
        _searchQuery,
        _categoryFilter,
        _dueStatusFilter,
        _refreshTrigger
    ) { q, c, d, r -> 
        // Including all parameters in the combined object ensures distinctUntilChanged
        // triggers correctly when any value, including the refresh trigger, changes.
        FilterState(q, c, d, r)
    }
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { state ->
            val ftsQuery = if (state.query.isNotBlank()) "${state.query}*" else null
            Pager(
                config = PagingConfig(
                    pageSize = 30,
                    prefetchDistance = 10,
                    enablePlaceholders = false
                ),
                pagingSourceFactory = {
                    networkRepository.getEntitiesWithSummariesPaged(ftsQuery, state.category)
                }
            ).flow
        }
        .map { pagingData ->
            val dueStatus = _dueStatusFilter.value
            pagingData.map { it.toCardUiModel() }
                .filter { card ->
                    when (dueStatus) {
                        "Has Due" -> card.isDue
                        "No Due" -> !card.isDue
                        "Receivable" -> card.balance > 0
                        "Payable" -> card.balance < 0
                        else -> true
                    }
                }
        }
        .cachedIn(viewModelScope)

    private data class FilterState(
        val query: String,
        val category: String?,
        val dueStatus: String?,
        val refreshTrigger: Int
    )

    val kpiStats: StateFlow<KpiStats> = combine(
        networkRepository.getTotalReceivable(),
        networkRepository.getTotalPayable(),
        networkRepository.getTotalContactCount(),
        networkRepository.getActiveDueCount()
    ) { receivable, payable, contactCount, dueCount ->
        KpiStats(
            totalReceivable = receivable,
            totalPayable = payable,
            totalContactCount = contactCount,
            activeDueCount = dueCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KpiStats())

    val recentMembers: StateFlow<List<NetworkCardUiModel>> = networkRepository.getRecentEntitiesWithSummaries()
        .map { list -> list.map { it.toCardUiModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeMembers: StateFlow<List<NetworkCardUiModel>> = networkRepository.getActiveEntitiesWithSummaries()
        .map { list -> list.map { it.toCardUiModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topMembers: StateFlow<List<NetworkCardUiModel>> = networkRepository.getTopEntitiesWithSummaries()
        .map { list -> list.map { it.toCardUiModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun applyFilter(category: String?, search: String, dueStatus: String? = null) {
        _searchQuery.value = search
        _categoryFilter.value = category
        _dueStatusFilter.value = dueStatus
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: String?) {
        _categoryFilter.value = category
    }

    fun setDueStatusFilter(status: String?) {
        _dueStatusFilter.value = status
    }

    fun setReliabilityFilter(reliability: String?) {
        _reliabilityFilter.value = reliability
    }

    fun setSortBy(sort: String) {
        _sortBy.value = sort
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _categoryFilter.value = null
        _dueStatusFilter.value = null
        _reliabilityFilter.value = null
        _sortBy.value = "A to Z"
    }

    private fun NetworkMemberUiModel.toCardUiModel() = NetworkCardUiModel(
        id = entity.id,
        name = entity.name,
        avatarChar = entity.name.take(1).uppercase(),
        subtext = entity.jobTitle ?: entity.companyName ?: entity.relationshipType,
        relationshipType = entity.relationshipType,
        balance = balance,
        formattedBalance = "৳%,.0f".format(abs(balance)),
        isDue = balance != 0.0,
        totalPaid = totalReceivable - balance.coerceAtLeast(0.0),
        totalReceivable = totalReceivable,
        totalPayable = totalPayable,
        transactionCount = transactionCount,
        lastActivity = lastActivity
    )

    data class KpiStats(
        val totalReceivable: Double = 0.0,
        val totalPayable: Double = 0.0,
        val totalContactCount: Int = 0,
        val activeDueCount: Int = 0
    )

    // Keep compatibility for now or refactor NetworkScreen
    val uiState: StateFlow<NetworkUiState> = combine(
        recentMembers,
        activeMembers,
        topMembers,
        kpiStats,
        networkRepository.getTotalNetworkBalance()
    ) { recent, active, top, kpi, balance ->
        NetworkUiState.Success(
            recentMembers = emptyList(),
            activeMembers = emptyList(),
            topMembers = emptyList(),
            totalBalance = balance,
            totalReceivable = kpi.totalReceivable,
            totalPayable = kpi.totalPayable,
            totalContactCount = kpi.totalContactCount,
            activeDueCount = kpi.activeDueCount,
            recentCards = recent,
            activeCards = active,
            topCards = top
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, NetworkUiState.Loading)

    fun addEntity(entity: NetworkEntity) {
        viewModelScope.launch {
            val result = addNetworkEntityUseCase(entity)
            when (result) {
                is com.nazrul.nextrack.core.common.result.NexResult.Success -> {
                    _refreshTrigger.value++
                    com.nazrul.nextrack.core.ui.components.ToastChannel.contact("Contact added • ${entity.name}")
                }
                is com.nazrul.nextrack.core.common.result.NexResult.Error -> {
                    com.nazrul.nextrack.core.ui.components.ToastChannel.error(result.exception.message ?: "Failed to add contact")
                }
                else -> {}
            }
        }
    }

    fun deleteEntity(entity: NetworkEntity) {
        viewModelScope.launch {
            networkRepository.deleteEntity(entity)
            _refreshTrigger.value++
            com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Contact deleted")
        }
    }
}

