package com.nazrul.nextrack.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.AppSettings
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val networkRepository: NetworkRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.getSettings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val allContacts: StateFlow<List<com.nazrul.nextrack.core.domain.model.NetworkEntity>> = networkRepository.getAllEntities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showCacheClearedToast = MutableStateFlow(false)
    val showCacheClearedToast: StateFlow<Boolean> = _showCacheClearedToast.asStateFlow()

    private val _showImportResetToast = MutableStateFlow(false)
    val showImportResetToast: StateFlow<Boolean> = _showImportResetToast.asStateFlow()

    private val _showDataClearedToast = MutableStateFlow(false)
    val showDataClearedToast: StateFlow<Boolean> = _showDataClearedToast.asStateFlow()

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform(settings.value))
        }
    }

    fun clearSmsCache() {
        viewModelScope.launch {
            settingsRepository.clearSmsCache()
            _showCacheClearedToast.value = true
        }
    }

    fun resetImportState() {
        viewModelScope.launch {
            settingsRepository.resetImportState()
            _showImportResetToast.value = true
        }
    }

    fun dismissToast() {
        _showCacheClearedToast.value = false
        _showImportResetToast.value = false
        _showDataClearedToast.value = false
    }

    fun clearAllData() {
        viewModelScope.launch {
            settingsRepository.clearAllData()
            _showDataClearedToast.value = true
        }
    }

}
