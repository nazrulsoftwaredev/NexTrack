package com.nazrul.nextrack.features.due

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

@HiltViewModel
class PersonDuesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dueRepository: DueRepository,
    private val getNetworkEntityByIdUseCase: GetNetworkEntityByIdUseCase,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    private val personId: Long = checkNotNull(savedStateHandle["personId"])
    val dueType: StateFlow<String> = MutableStateFlow(savedStateHandle["dueType"] ?: "Payable")

    val dues: StateFlow<List<Due>> = dueRepository.getDuesByClient(personId)
        .map { list -> list.filter { it.type.name == dueType.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _person = MutableStateFlow<NetworkEntity?>(null)
    val person: StateFlow<NetworkEntity?> = _person.asStateFlow()

    init {
        viewModelScope.launch { syncOrchestrator.syncDues() }
        viewModelScope.launch {
            _person.value = getNetworkEntityByIdUseCase(personId)
        }
    }
}
