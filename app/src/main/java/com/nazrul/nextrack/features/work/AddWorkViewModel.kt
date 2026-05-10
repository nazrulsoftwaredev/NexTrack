package com.nazrul.nextrack.features.work

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.AddWorkLogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddWorkUiState(
    val date: Long = System.currentTimeMillis(),
    val networkEntities: List<NetworkEntity> = emptyList(),
    val isLoading: Boolean = false
)

@HiltViewModel
class AddWorkViewModel @Inject constructor(
    private val addWorkLogUseCase: AddWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddWorkUiState())
    val uiState: StateFlow<AddWorkUiState> = _uiState.asStateFlow()

    init {
        val dateMillis = savedStateHandle.get<String>("date")?.toLongOrNull() ?: System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(date = dateMillis)
        loadNetworkEntities()
    }

    private fun loadNetworkEntities() {
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect { entities ->
                _uiState.value = _uiState.value.copy(networkEntities = entities)
            }
        }
    }

    fun setDate(date: Long) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun saveWork(
        networkEntityId: Long,
        title: String,
        category: String,
        description: String,
        status: String,
        location: String
    ) {
        viewModelScope.launch {
            addWorkLogUseCase(
                WorkLog(
                    networkEntityId = networkEntityId,
                    title = title,
                    category = category,
                    description = description,
                    date = _uiState.value.date,
                    status = status,
                    location = location
                )
            )
        }
    }
}
