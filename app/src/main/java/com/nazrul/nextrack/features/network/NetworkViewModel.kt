package com.nazrul.nextrack.features.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.nazrul.nextrack.core.domain.model.NetworkCardUiModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.NetworkMemberUiModel
import com.nazrul.nextrack.core.domain.usecase.network.AddNetworkEntityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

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
    private val networkRepository: com.nazrul.nextrack.core.domain.repository.NetworkRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _categoryFilter = MutableStateFlow<String?>(null)
    val categoryFilter: StateFlow<String?> = _categoryFilter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val membersPaged: Flow<PagingData<NetworkCardUiModel>> = combine(_searchQuery, _categoryFilter) { q, c -> q to c }
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { (query, category) ->
            val ftsQuery = if (query.isNotBlank()) "$query*" else null
            Pager(
                config = PagingConfig(
                    pageSize = 30,
                    prefetchDistance = 10,
                    enablePlaceholders = false
                ),
                pagingSourceFactory = {
                    networkRepository.getEntitiesWithSummariesPaged(ftsQuery, category)
                }
            ).flow
        }
        .map { pagingData ->
            pagingData.map { it.toCardUiModel() }
        }
        .cachedIn(viewModelScope)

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

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: String?) {
        _categoryFilter.value = category
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _categoryFilter.value = null
    }

    private fun NetworkMemberUiModel.toCardUiModel() = NetworkCardUiModel(
        id = entity.id,
        name = entity.name,
        avatarChar = entity.name.take(1).uppercase(),
        subtext = entity.jobTitle ?: entity.relationshipType,
        relationshipType = entity.relationshipType,
        balance = balance,
        formattedBalance = "৳%,.0f".format(abs(balance)),
        isDue = balance != 0.0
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
            addNetworkEntityUseCase(entity)
            com.nazrul.nextrack.core.ui.components.ToastChannel.contact("Contact added • ${entity.name}")
        }
    }

    fun deleteEntity(entity: NetworkEntity) {
        viewModelScope.launch {
            networkRepository.deleteEntity(entity)
            com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Contact deleted")
        }
    }
}

