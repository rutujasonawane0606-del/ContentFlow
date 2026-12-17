package com.contentflow.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.platform.IdGenerator
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.platform.ShareHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScriptEditorUiState(
    val script: Script? = null,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val autoSaveStatusText: String = "Auto-save active",
    val activeSectionTab: Int = 0 // 0 = Script Editor, 1 = Workflow & Schedule, 2 = Captions & Notes
)

class ScriptEditorViewModel(
    private val repository: CreatorRepository,
    private val shareHelper: ShareHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScriptEditorUiState())
    val uiState: StateFlow<ScriptEditorUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private var loadedKey: String? = null
    private var isDeleted = false

    fun load(scriptId: String?, initialPublishingDateMillis: Long?) {
        val key = "${scriptId ?: "new"}_${initialPublishingDateMillis ?: -1L}"
        if (loadedKey == key && _uiState.value.isLoaded) return
        loadedKey = key
        isDeleted = false

        viewModelScope.launch {
            val existing = if (!scriptId.isNullOrBlank()) {
                repository.getScriptById(scriptId)
            } else {
                null
            }
            val now = PlatformTime.currentTimeMillis()
            val script = existing ?: Script(
                id = IdGenerator.newId("scr"),
                title = "",
                description = "",
                body = "",
                status = if (initialPublishingDateMillis != null) ScriptStatus.SCHEDULED else ScriptStatus.IDEA,
                platform = PlatformType.INSTAGRAM,
                category = ScriptCategory.TECH,
                editorName = "",
                publishingDateMillis = initialPublishingDateMillis,
                reminderEnabled = initialPublishingDateMillis != null,
                isFavorite = false,
                instagramCaption = "",
                youtubeDescription = "",
                hashtags = "",
                voiceOverNotes = "",
                thumbnailIdea = "",
                createdAtMillis = now,
                updatedAtMillis = now
            )

            _uiState.value = ScriptEditorUiState(
                script = script,
                isLoaded = true,
                autoSaveStatusText = if (existing != null) {
                    "Last saved ${DateFormatter.formatTime(existing.updatedAtMillis)}"
                } else {
                    "Auto-save active"
                }
            )
        }
    }

    fun selectTab(tabIndex: Int) {
        _uiState.update { it.copy(activeSectionTab = tabIndex) }
    }

    fun updateScript(transform: (Script) -> Script) {
        if (isDeleted) return
        val current = _uiState.value.script ?: return
        val updated = transform(current)
        _uiState.update {
            it.copy(
                script = updated,
                isSaving = true,
                autoSaveStatusText = "Saving..."
            )
        }
        scheduleAutoSave(updated)
    }

    private fun scheduleAutoSave(snapshot: Script) {
        if (isDeleted) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(800L)
            persistNow(snapshot)
        }
    }

    fun saveImmediately(onSaved: () -> Unit = {}) {
        if (isDeleted) {
            onSaved()
            return
        }
        val current = _uiState.value.script ?: run {
            onSaved()
            return
        }
        autoSaveJob?.cancel()
        viewModelScope.launch {
            if (!isDeleted && (current.title.isNotBlank() || current.body.isNotBlank() || current.description.isNotBlank())) {
                persistNow(current)
            }
            onSaved()
        }
    }

    private suspend fun persistNow(script: Script) {
        if (isDeleted) return
        val saved = repository.saveScript(script)
        _uiState.update {
            it.copy(
                script = saved,
                isSaving = false,
                autoSaveStatusText = "Auto-saved • ${DateFormatter.formatTime(saved.updatedAtMillis)}"
            )
        }
    }

    fun duplicateCurrent(onDuplicated: (String) -> Unit) {
        if (isDeleted) return
        val current = _uiState.value.script ?: return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            val saved = repository.saveScript(current)
            val duplicated = repository.duplicateScript(saved.id)
            if (duplicated != null) {
                onDuplicated(duplicated.id)
            }
        }
    }

    fun deleteCurrent(onDeleted: () -> Unit) {
        val current = _uiState.value.script ?: return
        isDeleted = true
        autoSaveJob?.cancel()
        _uiState.update { it.copy(script = null, isSaving = false) }
        viewModelScope.launch {
            repository.deleteScript(current.id)
            onDeleted()
        }
    }

    fun shareCurrentAsPdf() {
        val current = _uiState.value.script ?: return
        shareHelper.shareScriptPdf(current)
    }

    fun shareCurrentAsText() {
        val s = _uiState.value.script ?: return
        val title = s.title.ifBlank { "Untitled Script" }
        val formatted = buildString {
            appendLine("🎬 $title")
            appendLine("Platform: ${s.platform.label} | Stage: ${s.status.stepNumber}. ${s.status.label}")
            if (s.editorName.isNotBlank()) appendLine("Editor: ${s.editorName}")
            s.publishingDateMillis?.let {
                appendLine("Schedule: ${DateFormatter.formatDate(it)} at ${DateFormatter.formatTime12Hour(it)}")
            }
            if (s.description.isNotBlank()) {
                appendLine()
                appendLine("Summary:")
                appendLine(s.description)
            }
            if (s.body.isNotBlank()) {
                appendLine()
                appendLine("Script:")
                appendLine(s.body)
            }
            if (s.voiceOverNotes.isNotBlank()) {
                appendLine()
                appendLine("Voice-Over Notes:")
                appendLine(s.voiceOverNotes)
            }
            if (s.thumbnailIdea.isNotBlank()) {
                appendLine()
                appendLine("Thumbnail Idea:")
                appendLine(s.thumbnailIdea)
            }
            val caption = s.instagramCaption.ifBlank { s.youtubeDescription }
            if (caption.isNotBlank()) {
                appendLine()
                appendLine("Caption / Description:")
                appendLine(caption)
            }
            if (s.hashtags.isNotBlank()) {
                appendLine()
                appendLine(s.hashtags)
            }
        }.trim()
        shareHelper.shareText(title, formatted)
    }
}
