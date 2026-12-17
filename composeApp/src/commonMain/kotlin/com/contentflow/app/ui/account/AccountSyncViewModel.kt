package com.contentflow.app.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.AuthResult
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.SyncReport
import com.contentflow.app.platform.AuthService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountSyncUiState(
    val isSignUpMode: Boolean = false,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val lastSyncReport: SyncReport? = null
)

class AccountSyncViewModel(
    private val authService: AuthService,
    private val repository: CreatorRepository
) : ViewModel() {

    val currentUser: StateFlow<AuthUser?> = authService.currentUser
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = authService.currentUser.value
        )

    private val _uiState = MutableStateFlow(AccountSyncUiState())
    val uiState: StateFlow<AccountSyncUiState> = _uiState.asStateFlow()

    val isFirebaseConfigured: Boolean
        get() = authService.isFirebaseAuthConfigured()

    val isGoogleConfigured: Boolean
        get() = authService.isGoogleSignInConfigured()

    fun setSignUpMode(isSignUp: Boolean) {
        _uiState.update {
            it.copy(isSignUpMode = isSignUp, errorMessage = null, statusMessage = null)
        }
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
    }

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun submitEmailAuth() {
        val current = _uiState.value
        if (current.email.isBlank() || current.password.length < 6) {
            _uiState.update {
                it.copy(errorMessage = "Enter a valid email and password (minimum 6 characters).")
            }
            return
        }
        if (current.isSignUpMode && current.name.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Please enter your creator name.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val result = if (current.isSignUpMode) {
                authService.signUpWithEmail(current.name, current.email, current.password)
            } else {
                authService.signInWithEmail(current.email, current.password)
            }
            handleAuthResult(result, autoSync = true)
        }
    }

    fun signInWithGoogle() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val result = authService.signInWithGoogle()
            handleAuthResult(result, autoSync = true)
        }
    }

    fun sendPasswordReset() {
        val email = _uiState.value.email.trim()
        if (email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your email first to receive a reset link.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            when (val result = authService.sendPasswordReset(email)) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(isBusy = false, statusMessage = "Password reset email sent to $email.")
                }
                is AuthResult.Error -> _uiState.update {
                    it.copy(isBusy = false, errorMessage = result.message)
                }
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val result = repository.syncAllWithCloud()
            result.fold(
                onSuccess = { report ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            lastSyncReport = report,
                            statusMessage = "Synced! Uploaded ${report.pushedCount} & pulled ${report.pulledCount} items."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Cloud sync failed."
                        )
                    }
                }
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            authService.signOut()
            _uiState.update {
                AccountSyncUiState(statusMessage = "Signed out. Local offline mode remains active.")
            }
        }
    }

    private suspend fun handleAuthResult(result: AuthResult, autoSync: Boolean) {
        when (result) {
            is AuthResult.Success -> {
                _uiState.update {
                    it.copy(
                        password = "",
                        statusMessage = "Welcome, ${result.user.displayName.ifBlank { result.user.email }}!"
                    )
                }
                if (autoSync) {
                    val syncRes = repository.syncAllWithCloud()
                    syncRes.onSuccess { report ->
                        _uiState.update {
                            it.copy(
                                lastSyncReport = report,
                                statusMessage = "Signed in & synced (${report.pushedCount} up, ${report.pulledCount} down)."
                            )
                        }
                    }
                }
                _uiState.update { it.copy(isBusy = false) }
            }
            is AuthResult.Error -> {
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = result.message)
                }
            }
        }
    }
}
