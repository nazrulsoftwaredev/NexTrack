package com.nazrul.nextrack.features.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.nazrul.nextrack.core.domain.model.BackupData
import com.nazrul.nextrack.core.domain.repository.FirestoreSyncRepository
import com.nazrul.nextrack.core.domain.repository.SyncStatus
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
    private val restoreDataUseCase: RestoreDataUseCase,
    private val firestoreSyncRepository: FirestoreSyncRepository
) : ViewModel() {

    private val _uiEvent = MutableStateFlow<BackupUiEvent>(BackupUiEvent.Idle)
    val uiEvent: StateFlow<BackupUiEvent> = _uiEvent.asStateFlow()

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val gson = Gson()

    init {
        viewModelScope.launch {
            firestoreSyncRepository.syncStatus.collect { _syncStatus.value = it }
        }
    }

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

    fun backupToCloud() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _uiEvent.value = BackupUiEvent.Loading
            firestoreSyncRepository.backupToFirestore()
                .onSuccess {
                    _uiEvent.value = BackupUiEvent.Success("Cloud backup complete.")
                    com.nazrul.nextrack.core.ui.components.ToastChannel.backup("Backup complete")
                }
                .onFailure {
                    _uiEvent.value = BackupUiEvent.Error("Cloud backup failed: ${it.message}")
                    com.nazrul.nextrack.core.ui.components.ToastChannel.error("Backup failed")
                }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _uiEvent.value = BackupUiEvent.Loading
            firestoreSyncRepository.restoreFromFirestore()
                .onSuccess {
                    _uiEvent.value = BackupUiEvent.Success("Cloud restore complete.")
                    com.nazrul.nextrack.core.ui.components.ToastChannel.backup("Restore complete")
                }
                .onFailure {
                    _uiEvent.value = BackupUiEvent.Error("Cloud restore failed: ${it.message}")
                    com.nazrul.nextrack.core.ui.components.ToastChannel.error("Restore failed")
                }
        }
    }

    fun resetEvent() {
        _uiEvent.value = BackupUiEvent.Idle
    }
}
