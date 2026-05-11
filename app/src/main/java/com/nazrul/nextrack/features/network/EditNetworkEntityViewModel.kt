package com.nazrul.nextrack.features.network

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntityByIdUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface EditNetworkUiState {
    object Loading : EditNetworkUiState
    data class Success(val entity: NetworkEntity) : EditNetworkUiState
    data class Error(val message: String) : EditNetworkUiState
}

@HiltViewModel
class EditNetworkEntityViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getNetworkEntityByIdUseCase: GetNetworkEntityByIdUseCase,
    private val networkRepository: NetworkRepository
) : ViewModel() {

    private val memberId: Long = checkNotNull(savedStateHandle["memberId"])

    private val _uiState = MutableStateFlow<EditNetworkUiState>(EditNetworkUiState.Loading)
    val uiState: StateFlow<EditNetworkUiState> = _uiState.asStateFlow()

    init {
        loadEntity()
    }

    private fun loadEntity() {
        viewModelScope.launch {
            val entity = getNetworkEntityByIdUseCase(memberId)
            if (entity != null) {
                _uiState.value = EditNetworkUiState.Success(entity)
            } else {
                _uiState.value = EditNetworkUiState.Error("Contact not found")
            }
        }
    }

    fun updateEntity(entity: NetworkEntity, onSuccess: () -> Unit) {
        viewModelScope.launch {
            networkRepository.updateEntity(entity)
            onSuccess()
            onSuccess()
        }
    }

    fun deleteEntity(onSuccess: () -> Unit) {
        val currentState = _uiState.value
        if (currentState is EditNetworkUiState.Success) {
            viewModelScope.launch {
                networkRepository.deleteEntity(currentState.entity)
                onSuccess()
            }
        }
    }
}
