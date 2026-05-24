package com.nazrul.nextrack.features.network

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntityByIdUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

sealed interface MemberDetailsUiState {
    object Loading : MemberDetailsUiState
    data class Success(
        val entity: NetworkEntity,
        val dues: List<Due>,
        val totalReceivable: Double,
        val totalPayable: Double
    ) : MemberDetailsUiState
    data class Error(val message: String) : MemberDetailsUiState
}

@HiltViewModel
class MemberDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getNetworkEntityByIdUseCase: GetNetworkEntityByIdUseCase,
    private val dueRepository: DueRepository,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    private val memberId: Long = checkNotNull(savedStateHandle["memberId"])

    private val _uiState = MutableStateFlow<MemberDetailsUiState>(MemberDetailsUiState.Loading)
    val uiState: StateFlow<MemberDetailsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { syncOrchestrator.syncNetwork() }
        loadMemberDetails()
    }

    private fun loadMemberDetails() {
        viewModelScope.launch {
            combine(
                flow { emit(getNetworkEntityByIdUseCase(memberId)) },
                dueRepository.getDuesByClient(memberId)
            ) { entity, memberDues ->
                if (entity == null) {
                    MemberDetailsUiState.Error("Member not found")
                } else {
                    val totalReceivable = memberDues
                        .filter { it.type == DueType.Receivable }
                        .sumOf { it.remainingAmount }
                    val totalPayable = memberDues
                        .filter { it.type == DueType.Payable }
                        .sumOf { it.remainingAmount }

                    MemberDetailsUiState.Success(
                        entity = entity,
                        dues = memberDues,
                        totalReceivable = totalReceivable,
                        totalPayable = totalPayable
                    )
                }
            }.catch { e ->
                _uiState.value = MemberDetailsUiState.Error(e.message ?: "Unknown error")
            }.collect {
                _uiState.value = it
            }
        }
    }
}
