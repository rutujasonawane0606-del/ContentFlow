package com.contentflow.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.DashboardSummary
import com.contentflow.app.platform.AuthService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val repository: CreatorRepository,
    authService: AuthService
) : ViewModel() {

    val summary: StateFlow<DashboardSummary> = repository.observeDashboardSummary()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardSummary()
        )

    val currentUser: StateFlow<AuthUser?> = authService.currentUser
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = authService.currentUser.value
        )

    val isCloudConfigured: Boolean
        get() = repository.isCloudSyncConfigured()

    fun toggleFavorite(scriptId: String) {
        viewModelScope.launch {
            repository.toggleScriptFavorite(scriptId)
        }
    }

    fun markSentUsed(scriptId: String) {
        viewModelScope.launch {
            repository.markScriptSent(scriptId)
        }
    }
}
