package com.contentflow.app.ui.teleprompter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.domain.model.teleprompterBodyText
import com.contentflow.app.platform.PrompterSettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TeleprompterUiState(
    val scripts: List<Script> = emptyList(),
    val activeScript: Script? = null,
    val settings: PrompterSettings = PrompterSettings(),
    val isLoaded: Boolean = false
)

class TeleprompterViewModel(
    private val repository: CreatorRepository,
    private val settingsStore: PrompterSettingsStore
) : ViewModel() {

    private val requestedScriptId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TeleprompterUiState> = combine(
        repository.observeAllScripts(),
        settingsStore.settings,
        requestedScriptId
    ) { allScripts, prompterSettings, pickedId ->
        val active = if (!pickedId.isNullOrBlank()) {
            allScripts.firstOrNull { it.id == pickedId }
        } else {
            null
        } ?: allScripts.firstOrNull { it.teleprompterBodyText.isNotBlank() }
            ?: allScripts.firstOrNull()

        TeleprompterUiState(
            scripts = allScripts,
            activeScript = active,
            settings = prompterSettings,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TeleprompterUiState()
    )

    fun setInitialScriptId(scriptId: String?) {
        if (!scriptId.isNullOrBlank()) {
            requestedScriptId.value = scriptId
        }
    }

    fun selectScript(scriptId: String) {
        requestedScriptId.value = scriptId
    }

    fun updateSettings(transform: (PrompterSettings) -> PrompterSettings) {
        viewModelScope.launch {
            settingsStore.updateSettings(transform)
        }
    }

    fun saveRecordedVideo(scriptId: String, videoUriString: String) {
        if (scriptId.isBlank() || videoUriString.isBlank()) return
        viewModelScope.launch {
            val current = repository.getScriptById(scriptId) ?: return@launch
            val nextStatus = if (current.status.stepNumber < ScriptStatus.RECORDED.stepNumber) {
                ScriptStatus.RECORDED
            } else {
                current.status
            }
            repository.saveScript(
                current.copy(
                    status = nextStatus,
                    recordedVideoUri = videoUriString
                )
            )
        }
    }

    fun clearRecordedVideo(scriptId: String, expectedUri: String) {
        if (scriptId.isBlank()) return
        viewModelScope.launch {
            val current = repository.getScriptById(scriptId) ?: return@launch
            if (current.recordedVideoUri == expectedUri) {
                repository.saveScript(current.copy(recordedVideoUri = ""))
            }
        }
    }

    fun markScriptAsRecorded(scriptId: String) {
        if (scriptId.isBlank()) return
        viewModelScope.launch {
            val current = repository.getScriptById(scriptId) ?: return@launch
            if (current.status.stepNumber < ScriptStatus.RECORDED.stepNumber) {
                repository.saveScript(current.copy(status = ScriptStatus.RECORDED))
            }
        }
    }
}
