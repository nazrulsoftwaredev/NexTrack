package com.nazrul.nextrack.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.AppSettings
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import com.nazrul.nextrack.core.database.util.DummyDataGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val dummyDataGenerator: DummyDataGenerator
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.getSettings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _showCacheClearedToast = MutableStateFlow(false)
    val showCacheClearedToast: StateFlow<Boolean> = _showCacheClearedToast.asStateFlow()

    private val _showImportResetToast = MutableStateFlow(false)
    val showImportResetToast: StateFlow<Boolean> = _showImportResetToast.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _showSeedingCompleteToast = MutableStateFlow(false)
    val showSeedingCompleteToast: StateFlow<Boolean> = _showSeedingCompleteToast.asStateFlow()

    private val _showDataClearedToast = MutableStateFlow(false)
    val showDataClearedToast: StateFlow<Boolean> = _showDataClearedToast.asStateFlow()

    private val _seedingError = MutableStateFlow<String?>(null)
    val seedingError: StateFlow<String?> = _seedingError.asStateFlow()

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
        _showSeedingCompleteToast.value = false
        _showDataClearedToast.value = false
        _seedingError.value = null
    }

    fun clearAllData() {
        viewModelScope.launch {
            settingsRepository.clearAllData()
            _showDataClearedToast.value = true
        }
    }

    fun seedDummyData() {
        viewModelScope.launch {
            _isSeeding.value = true
            _seedingError.value = null
            try {
                dummyDataGenerator.generateAll()
                _showSeedingCompleteToast.value = true
            } catch (e: Exception) {
                _seedingError.value = e.message ?: "Unknown error occurred"
                e.printStackTrace()
            } finally {
                _isSeeding.value = false
            }
        }
    }
}
