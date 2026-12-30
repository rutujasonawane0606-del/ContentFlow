package com.contentflow.app.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.AuthResult
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.SyncReport
import com.contentflow.app.platform.AuthService
import com.contentflow.app.platform.ClipboardHelper
import com.contentflow.app.platform.CloudSyncService
import com.contentflow.app.platform.CloudSyncStatus
import com.contentflow.app.platform.PrompterSettingsStore
import com.contentflow.app.platform.ShareHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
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

object ContentFlowSupportConfig {
    const val SUPPORT_EMAIL = "appstudio.support1@gmail.com"
    const val APP_VERSION = "1.0.0"
}

class AccountSyncViewModel(
    private val authService: AuthService,
    private val repository: CreatorRepository,
    private val cloudSyncService: CloudSyncService,
    private val shareHelper: ShareHelper,
    private val clipboardHelper: ClipboardHelper,
    private val settingsStore: PrompterSettingsStore
) : ViewModel() {

    val isDarkMode: StateFlow<Boolean> = settingsStore.settings
        .map { it.darkModeEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    val hasSeenOnboarding: StateFlow<Boolean?> = settingsStore.settings
        .map<_, Boolean?> { it.hasSeenOnboarding }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun markOnboardingSeen() {
        viewModelScope.launch {
            settingsStore.updateSettings { current ->
                if (current.hasSeenOnboarding) current else current.copy(hasSeenOnboarding = true)
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.updateSettings { it.copy(darkModeEnabled = enabled) }
        }
    }

    val currentUser: StateFlow<AuthUser?> = authService.currentUser
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = authService.currentUser.value
        )

    val cloudSyncStatus: StateFlow<CloudSyncStatus> = cloudSyncService.syncStatus
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = cloudSyncService.syncStatus.value
        )

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    fun syncPendingIfNeeded() {
        viewModelScope.launch {
            currentUser.value?.uid?.takeIf { it.isNotBlank() }?.let { uid ->
                repository.prepareForAccountSession(uid)
            }
            repository.syncPendingScriptsIfNeeded()
        }
    }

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
            currentUser.value?.uid?.takeIf { it.isNotBlank() }?.let { uid ->
                repository.prepareForAccountSession(uid)
            }
            val result = repository.syncAllWithCloud()
            result.fold(
                onSuccess = { report ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            lastSyncReport = report,
                            statusMessage = "Everything is backed up automatically ✓"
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

    fun signOut(clearLocalData: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            authService.signOut()
            if (clearLocalData) {
                repository.clearLocalUserData()
            } else {
                repository.clearSyncQueueOnSignOut()
            }
            _uiState.update {
                AccountSyncUiState(
                    statusMessage = if (clearLocalData) {
                        "Signed out & local device data cleared."
                    } else {
                        "Signed out. Local offline mode remains active."
                    }
                )
            }
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            if (authService.isRecentSignInRequiredForDelete()) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = "Security check: Please tap Sign Out and Sign In again, then tap Delete Account."
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            if (cloudSyncService.isCloudConfigured()) {
                val cloudDeleted = cloudSyncService.deleteAllUserData()
                if (!cloudDeleted) {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = cloudSyncService.lastSyncError()
                                ?: "Could not delete cloud backup. Please check your connection and try again."
                        )
                    }
                    return@launch
                }
            }
            when (val res = authService.deleteAccount()) {
                is AuthResult.Success -> {
                    _uiState.update {
                        AccountSyncUiState(
                            statusMessage = "Account & cloud backup deleted. Your local scripts remain safe on this device."
                        )
                    }
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = res.message)
                    }
                }
            }
        }
    }

    private suspend fun handleAuthResult(result: AuthResult, autoSync: Boolean) {
        when (result) {
            is AuthResult.Success -> {
                if (result.user.uid.isNotBlank()) {
                    repository.prepareForAccountSession(result.user.uid)
                }
                val welcomeName = result.user.displayName.ifBlank { result.user.email }
                _uiState.update {
                    it.copy(
                        password = "",
                        statusMessage = "Welcome, $welcomeName!"
                    )
                }
                if (autoSync) {
                    val syncRes = repository.syncAllWithCloud()
                    syncRes
                        .onSuccess { report ->
                            _uiState.update {
                                it.copy(
                                    lastSyncReport = report,
                                    statusMessage = "Welcome, $welcomeName! Auto-backup active ✓"
                                )
                            }
                        }
                        .onFailure { err ->
                            _uiState.update {
                                it.copy(
                                    errorMessage = "Signed in as $welcomeName, but cloud sync failed: ${err.message ?: "Check Firestore rules or internet connection."}"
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

    fun sendFeedbackViaEmail(category: String, message: String) {
        val cleaned = message.trim()
        if (cleaned.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please write your feedback or feature idea first.") }
            return
        }
        val formatted = formatFeedbackBody(category, cleaned)
        clipboardHelper.copyText("ContentFlow Feedback", formatted)
        val subject = "[ContentFlow v${ContentFlowSupportConfig.APP_VERSION}] $category"
        val opened = shareHelper.sendEmail(
            to = ContentFlowSupportConfig.SUPPORT_EMAIL,
            subject = subject,
            body = formatted
        )
        if (!opened) {
            shareHelper.shareText(subject, formatted)
        }
        _uiState.update {
            it.copy(
                errorMessage = null,
                statusMessage = if (opened) {
                    "Feedback mail sent! Thank you ✓"
                } else {
                    "Share menu opened to send feedback ✓"
                }
            )
        }
    }

    fun shareOrCopyFeedback(category: String, message: String) {
        val cleaned = message.trim()
        if (cleaned.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please write your feedback or feature idea first.") }
            return
        }
        val formatted = formatFeedbackBody(category, cleaned)
        val subject = "ContentFlow Feedback • $category"
        clipboardHelper.copyText("ContentFlow Feedback", formatted)
        shareHelper.shareText(subject, formatted)
        _uiState.update {
            it.copy(
                errorMessage = null,
                statusMessage = "Feedback ready to share & copied to clipboard ✓"
            )
        }
    }

    private fun formatFeedbackBody(category: String, message: String): String {
        val userTag = currentUser.value?.email?.takeIf { it.isNotBlank() } ?: "Offline Creator"
        return buildString {
            appendLine("Category: $category")
            appendLine("App Version: ${ContentFlowSupportConfig.APP_VERSION}")
            appendLine("Account: $userTag")
            appendLine()
            append(message)
        }
    }
}
