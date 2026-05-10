package com.nazrul.nextrack.features.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.usecase.network.AddNetworkEntityUseCase
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NetworkViewModel @Inject constructor(
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val addNetworkEntityUseCase: AddNetworkEntityUseCase,
    private val networkRepository: com.nazrul.nextrack.core.domain.repository.NetworkRepository // Using repository directly for delete for now
) : ViewModel() {

    private val _entities = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val entities: StateFlow<List<NetworkEntity>> = _entities.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadEntities()
    }

    private fun loadEntities() {
        _isLoading.value = true
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect {
                _entities.value = it
                _isLoading.value = false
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

