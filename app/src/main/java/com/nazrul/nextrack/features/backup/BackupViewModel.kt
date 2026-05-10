package com.nazrul.nextrack.features.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.nazrul.nextrack.core.domain.model.BackupData
import com.nazrul.nextrack.core.domain.usecase.backup.GetBackupDataUseCase
import com.nazrul.nextrack.core.domain.usecase.backup.RestoreDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class BackupUiEvent {
    object Idle : BackupUiEvent()
    object Loading : BackupUiEvent()
    data class Success(val message: String) : BackupUiEvent()
    data class Error(val message: String) : BackupUiEvent()
}

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val getBackupDataUseCase: GetBackupDataUseCase,
    private val restoreDataUseCase: RestoreDataUseCase
) : ViewModel() {

    private val _uiEvent = MutableStateFlow<BackupUiEvent>(BackupUiEvent.Idle)
    val uiEvent: StateFlow<BackupUiEvent> = _uiEvent.asStateFlow()

    private val gson = Gson()

    fun exportData(): String? {
        var json: String? = null
        viewModelScope.launch {
            _uiEvent.value = BackupUiEvent.Loading
            try {
                val data = getBackupDataUseCase()
                json = gson.toJson(data)
                _uiEvent.value = BackupUiEvent.Success("Data exported successfully.")
            } catch (e: Exception) {
                _uiEvent.value = BackupUiEvent.Error("Export failed: ${e.message}")
            }
        }
        return json // Note: This might return null because launch is async. 
    }

    // Better version for UI
    fun onExportClick(onJsonReady: (String) -> Unit) {
        viewModelScope.launch {
            _uiEvent.value = BackupUiEvent.Loading
            try {
                val data = getBackupDataUseCase()
                val json = gson.toJson(data)
                onJsonReady(json)
                _uiEvent.value = BackupUiEvent.Success("Backup JSON ready.")
            } catch (e: Exception) {
                _uiEvent.value = BackupUiEvent.Error("Export failed: ${e.message}")
            }
        }
    }

    fun importData(json: String) {
        viewModelScope.launch {
            _uiEvent.value = BackupUiEvent.Loading
            try {
                val data = gson.fromJson(json, BackupData::class.java)
                restoreDataUseCase(data)
                _uiEvent.value = BackupUiEvent.Success("Data restored successfully.")
            } catch (e: Exception) {
                _uiEvent.value = BackupUiEvent.Error("Restore failed: ${e.message}")
            }
        }
    }
    
    fun resetEvent() {
        _uiEvent.value = BackupUiEvent.Idle
    }
}
