package com.nazrul.nextrack.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.common.result.NexException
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
    val isDeleting: Boolean = false,
    val needsReAuth: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var pendingDeleteCallback: (() -> Unit)? = null

    init {
        authRepository.currentUser?.let { user ->
            _uiState.value = ProfileUiState(
                displayName = user.displayName ?: "",
                email = user.email ?: "",
                photoUrl = user.photoUrl
            )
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
                .onFailure { e ->
                    if (e is NexException.ReAuthRequiredException) {
                        pendingDeleteCallback = onDeleted
                        _uiState.value = _uiState.value.copy(needsReAuth = true, isDeleting = false)
                    } else {
                        ToastChannel.error(e.message ?: "Failed to delete account")
                        _uiState.value = _uiState.value.copy(isDeleting = false)
                    }
                }
        }
    }

    fun completeDeleteWithReauth(idToken: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDeleting = true, needsReAuth = false)
            authRepository.deleteAccountWithReauth(idToken)
                .onSuccess {
                    ToastChannel.delete("Account deleted")
                    pendingDeleteCallback?.invoke()
                    pendingDeleteCallback = null
                }
                .onFailure {
                    ToastChannel.error(it.message ?: "Failed to delete account")
                    pendingDeleteCallback = null
                }
            _uiState.value = _uiState.value.copy(isDeleting = false)
        }
    }

    fun cancelReAuth() {
        _uiState.value = _uiState.value.copy(needsReAuth = false)
        pendingDeleteCallback = null
    }
}
