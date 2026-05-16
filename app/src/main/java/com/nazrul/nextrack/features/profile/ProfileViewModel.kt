package com.nazrul.nextrack.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.repository.AuthRepository
import com.nazrul.nextrack.core.ui.components.ToastChannel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        authRepository.currentUser?.let { user ->
            _uiState.value = ProfileUiState(
                displayName = user.displayName ?: "",
                email = user.email ?: "",
                photoUrl = user.photoUrl
            )
        }
    }

    fun updateName(name: String) {
        _uiState.value = _uiState.value.copy(displayName = name)
    }

    fun saveName() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            authRepository.updateDisplayName(_uiState.value.displayName)
                .onSuccess { ToastChannel.success("Name updated") }
                .onFailure { ToastChannel.error("Failed to update name") }
            _uiState.value = _uiState.value.copy(isSaving = false)
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDeleting = true)
            authRepository.deleteAccount()
                .onSuccess {
                    ToastChannel.delete("Account deleted")
                    onDeleted()
                }
                .onFailure {
                    ToastChannel.error(it.message ?: "Failed to delete account")
                }
            _uiState.value = _uiState.value.copy(isDeleting = false)
        }
    }
}
