package com.nazrul.nextrack.features.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.usecase.network.AddNetworkEntityUseCase
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface NetworkUiState {
    object Loading : NetworkUiState
    data class Success(
        val members: List<NetworkMemberUiModel>,
        val totalBalance: Double
    ) : NetworkUiState
    data class Error(val message: String) : NetworkUiState
}

data class NetworkMemberUiModel(
    val entity: NetworkEntity,
    val balance: Double = 0.0,
    val lastActivity: Long? = null
)

@HiltViewModel
class NetworkViewModel @Inject constructor(
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val addNetworkEntityUseCase: AddNetworkEntityUseCase,
    private val getDuesUseCase: com.nazrul.nextrack.core.domain.usecase.due.GetDuesUseCase,
    private val networkRepository: com.nazrul.nextrack.core.domain.repository.NetworkRepository // Using repository directly for delete for now
) : ViewModel() {

    private val _uiState = MutableStateFlow<NetworkUiState>(NetworkUiState.Loading)
    val uiState: StateFlow<NetworkUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            combine(
                getNetworkEntitiesUseCase(),
                getDuesUseCase()
            ) { entities, dues ->
                val memberUiModels = entities.map { entity ->
                    val entityDues = dues.filter { it.networkEntityId == entity.id }
                    val totalReceivable = entityDues
                        .filter { it.type == DueType.Receivable }
                        .sumOf { it.remainingAmount }
                    val totalPayable = entityDues
                        .filter { it.type == DueType.Payable }
                        .sumOf { it.remainingAmount }
                    
                    NetworkMemberUiModel(
                        entity = entity,
                        balance = totalReceivable - totalPayable
                    )
                }
                
                NetworkUiState.Success(
                    members = memberUiModels,
                    totalBalance = memberUiModels.sumOf { it.balance }
                )
            }.collect {
                _uiState.value = it
            }
        }
    }

    fun addEntity(name: String, type: String, phone: String) {
        viewModelScope.launch {
            addNetworkEntityUseCase(
                NetworkEntity(
                    name = name, type = type, phone = phone
                )
            )
        }
    }

    fun deleteEntity(entity: NetworkEntity) {
        viewModelScope.launch {
            networkRepository.deleteEntity(entity)
        }
    }
}

