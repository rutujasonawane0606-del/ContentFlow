package com.contentflow.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.domain.model.isValidWebUrl
import com.contentflow.app.domain.model.normalizeWebUrl
import com.contentflow.app.platform.ClipboardHelper
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.platform.IdGenerator
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.platform.ShareHelper
import com.contentflow.app.platform.VoiceInputHelper
import com.contentflow.app.platform.VoiceInputState
import com.contentflow.app.platform.VoiceLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class VoiceTargetField {
    TITLE,
    DESCRIPTION,
    BODY,
    CAPTION,
    YOUTUBE_DESCRIPTION,
    VOICE_OVER
}

data class ScriptEditorUiState(
    val script: Script? = null,
    val isLoaded: Boolean = false,
    val isEditMode: Boolean = true,
    val isSaving: Boolean = false,
    val autoSaveStatusText: String = "Auto-save active",
    val activeSectionTab: Int = 0, // 0 = Script Editor, 1 = Workflow & Schedule, 2 = Captions & Notes
    val voiceTargetField: VoiceTargetField? = null,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.ENGLISH,
    val studioCaptions: List<CaptionTemplate> = emptyList(),
    val studioLinks: List<CreatorLink> = emptyList(),
    val studioHashtags: List<HashtagGroup> = emptyList()
)

class ScriptEditorViewModel(
    private val repository: CreatorRepository,
    private val shareHelper: ShareHelper,
    private val clipboardHelper: ClipboardHelper,
    private val voiceInputHelper: VoiceInputHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScriptEditorUiState())
    val uiState: StateFlow<ScriptEditorUiState> = _uiState.asStateFlow()
    val voiceState: StateFlow<VoiceInputState> = voiceInputHelper.state

    init {
        viewModelScope.launch {
            voiceInputHelper.state.collect { vs ->
                if (!vs.isListening && _uiState.value.voiceTargetField != null) {
                    _uiState.update { it.copy(voiceTargetField = null) }
                }
            }
        }
        viewModelScope.launch {
            repository.observeCaptions().collect { list ->
                _uiState.update { it.copy(studioCaptions = list) }
            }
        }
        viewModelScope.launch {
            repository.observeLinks().collect { list ->
                _uiState.update { it.copy(studioLinks = list) }
            }
        }
        viewModelScope.launch {
            repository.observeHashtagGroups().collect { list ->
                _uiState.update { it.copy(studioHashtags = list) }
            }
        }
    }

    fun selectVoiceLanguage(language: VoiceLanguage) {
        _uiState.update { it.copy(voiceLanguage = language) }
    }

    fun toggleVoiceInput(field: VoiceTargetField) {
        val currentlyListening = voiceInputHelper.state.value.isListening
        val activeField = _uiState.value.voiceTargetField
        if (currentlyListening && activeField == field) {
            voiceInputHelper.stopListening()
            _uiState.update { it.copy(voiceTargetField = null) }
            return
        }
        if (currentlyListening) {
            voiceInputHelper.stopListening()
        }
        _uiState.update { it.copy(voiceTargetField = field) }
        voiceInputHelper.startListening(_uiState.value.voiceLanguage.tag) { spoken ->
            appendSpokenToField(field, spoken)
        }
    }

    fun clearVoiceError() {
        voiceInputHelper.clearError()
    }

    private fun appendSpokenToField(field: VoiceTargetField, spoken: String) {
        val clean = spoken.trim()
        if (clean.isEmpty()) return
        updateScript { script ->
            when (field) {
                VoiceTargetField.TITLE -> script.copy(title = appendVoiceText(script.title, clean))
                VoiceTargetField.DESCRIPTION -> script.copy(description = appendVoiceText(script.description, clean))
                VoiceTargetField.BODY -> script.copy(body = appendVoiceText(script.body, clean))
                VoiceTargetField.CAPTION -> script.copy(instagramCaption = appendVoiceText(script.instagramCaption, clean))
                VoiceTargetField.YOUTUBE_DESCRIPTION -> script.copy(youtubeDescription = appendVoiceText(script.youtubeDescription, clean))
                VoiceTargetField.VOICE_OVER -> script.copy(voiceOverNotes = appendVoiceText(script.voiceOverNotes, clean))
            }
        }
    }

    private fun appendVoiceText(existing: String, spoken: String): String {
        if (existing.isBlank()) return spoken
        val needsSpace = !existing.endsWith(" ") && !existing.endsWith("\n")
        return if (needsSpace) "$existing $spoken" else "$existing$spoken"
    }

    override fun onCleared() {
        autoSaveJob?.cancel()
        voiceInputHelper.stopListening()
        super.onCleared()
    }

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoSaveJob: Job? = null
    private var loadedKey: String? = null
    private var isDeleted = false
    private var startedFromExisting = false
    private var hasPersistedToDb = false

    fun load(scriptId: String?, initialPublishingDateMillis: Long?, startInEditMode: Boolean = false) {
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
            startedFromExisting = existing != null
            hasPersistedToDb = existing != null
            val now = PlatformTime.currentTimeMillis()
            val script = existing ?: Script(
                id = IdGenerator.newId("scr"),
                title = "",
                description = "",
                body = "",
                status = if (initialPublishingDateMillis != null) ScriptStatus.SCHEDULED else ScriptStatus.DRAFT,
                platform = PlatformType.INSTAGRAM,
                category = ScriptCategory.TECH,
                editorName = "",
                publishingDateMillis = initialPublishingDateMillis,
                reminderEnabled = initialPublishingDateMillis != null,
                isFavorite = false,
                instagramCaption = "",
                youtubeDescription = "",
                hashtags = "",
                links = "",
                voiceOverNotes = "",
                thumbnailIdea = "",
                createdAtMillis = now,
                updatedAtMillis = now
            )

            _uiState.update {
                it.copy(
                    script = script,
                    isLoaded = true,
                    isEditMode = existing == null || startInEditMode,
                    autoSaveStatusText = if (existing != null) "Saved ✓" else "Write content to save"
                )
            }
        }
    }

    fun canSaveOrShare(): Boolean = _uiState.value.script?.hasWrittenContent() == true

    fun enterEditMode() {
        _uiState.update { it.copy(isEditMode = true) }
    }

    fun exitEditModeToOverview(onEmptyRejected: () -> Unit = {}) {
        val current = _uiState.value.script ?: return
        if (!current.hasWrittenContent()) {
            _uiState.update {
                it.copy(
                    isSaving = false,
                    autoSaveStatusText = "Write content to save"
                )
            }
            onEmptyRejected()
            return
        }
        voiceInputHelper.stopListening()
        _uiState.update { it.copy(voiceTargetField = null) }
        saveImmediately {
            _uiState.update { it.copy(isEditMode = false) }
        }
    }

    fun copySectionText(label: String, text: String) {
        clipboardHelper.copyText(label, text)
    }

    fun selectTab(tabIndex: Int) {
        voiceInputHelper.stopListening()
        _uiState.update { it.copy(activeSectionTab = tabIndex, voiceTargetField = null) }
    }

    fun updateScript(transform: (Script) -> Script) {
        if (isDeleted) return
        val current = _uiState.value.script ?: return
        val updated = transform(current)
        val canSave = updated.hasWrittenContent()
        _uiState.update {
            it.copy(
                script = updated,
                isSaving = canSave,
                autoSaveStatusText = if (canSave) "Saving..." else "Write content to save"
            )
        }
        scheduleAutoSave(updated)
    }

    private fun appendBlock(existing: String, addition: String, separator: String = "\n\n"): String {
        val cleanAdd = addition.trim()
        if (cleanAdd.isEmpty()) return existing
        return if (existing.isBlank()) cleanAdd else "${existing.trimEnd()}$separator$cleanAdd"
    }

    fun insertToCaption(text: String) {
        updateScript { it.copy(instagramCaption = appendBlock(it.instagramCaption, text)) }
    }

    fun insertToDescription(text: String) {
        updateScript { it.copy(youtubeDescription = appendBlock(it.youtubeDescription, text)) }
    }

    fun insertToHashtags(tags: String) {
        updateScript { it.copy(hashtags = appendBlock(it.hashtags, tags, separator = " ")) }
    }

    fun insertToLinks(linksText: String) {
        val validUrls = linksText
            .lineSequence()
            .map { it.trim() }
            .filter { isValidWebUrl(it) }
            .map { normalizeWebUrl(it) }
            .distinct()
            .toList()
        if (validUrls.isEmpty()) return
        updateScript { current ->
            val existingLines = current.links
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
            val merged = (existingLines + validUrls).distinct()
            current.copy(links = merged.joinToString("\n"))
        }
    }

    private fun scheduleAutoSave(snapshot: Script) {
        if (isDeleted) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(800L)
            if (snapshot.hasWrittenContent()) {
                persistNow(snapshot)
            } else {
                if (!startedFromExisting && hasPersistedToDb) {
                    repository.deleteScript(snapshot.id)
                    hasPersistedToDb = false
                }
                _uiState.update {
                    it.copy(isSaving = false, autoSaveStatusText = "Write content to save")
                }
            }
        }
    }

    private fun Script.hasWrittenContent(): Boolean {
        return title.isNotBlank() ||
            description.isNotBlank() ||
            body.isNotBlank() ||
            instagramCaption.isNotBlank() ||
            youtubeDescription.isNotBlank() ||
            hashtags.isNotBlank() ||
            links.isNotBlank() ||
            voiceOverNotes.isNotBlank() ||
            thumbnailIdea.isNotBlank()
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
        persistScope.launch {
            if (!isDeleted) {
                if (current.hasWrittenContent()) {
                    persistNow(current)
                } else if (!startedFromExisting && hasPersistedToDb) {
                    repository.deleteScript(current.id)
                    hasPersistedToDb = false
                }
            }
            withContext(Dispatchers.Main) {
                onSaved()
            }
        }
    }

    private suspend fun persistNow(script: Script) {
        if (isDeleted || !script.hasWrittenContent()) return
        val saved = repository.saveScript(script)
        hasPersistedToDb = true
        _uiState.update { state ->
            if (state.script == script) {
                state.copy(
                    script = saved,
                    isSaving = false,
                    autoSaveStatusText = "Saved ✓"
                )
            } else {
                state.copy(
                    isSaving = false,
                    autoSaveStatusText = "Saved ✓"
                )
            }
        }
    }

    fun duplicateCurrent(onDuplicated: (String) -> Unit) {
        if (isDeleted) return
        val current = _uiState.value.script ?: return
        if (!current.hasWrittenContent()) return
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
            if (hasPersistedToDb) {
                repository.deleteScript(current.id)
                hasPersistedToDb = false
            }
            onDeleted()
        }
    }

    fun toggleSentUsed() {
        val current = _uiState.value.script ?: return
        if (!current.hasWrittenContent()) return
        val now = PlatformTime.currentTimeMillis()
        updateScript {
            if (it.sentAtMillis != null) {
                it.copy(sentAtMillis = null)
            } else {
                it.copy(sentAtMillis = now)
            }
        }
        saveImmediately()
    }

    fun markSentNow() {
        val current = _uiState.value.script ?: return
        if (!current.hasWrittenContent()) return
        val now = PlatformTime.currentTimeMillis()
        updateScript { it.copy(sentAtMillis = now) }
        saveImmediately()
    }

    fun shareCurrentAsPdf() {
        val current = _uiState.value.script ?: return
        if (!current.hasWrittenContent()) return
        markSentNow()
        shareHelper.shareScriptPdf(current)
    }

    fun shareCurrentAsText() {
        val s = _uiState.value.script ?: return
        if (!s.hasWrittenContent()) return
        markSentNow()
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
            if (s.links.isNotBlank()) {
                appendLine()
                appendLine("Links & References:")
                appendLine(s.links)
            }
            if (s.hashtags.isNotBlank()) {
                appendLine()
                appendLine(s.hashtags)
            }
        }.trim()
        shareHelper.shareText(title, formatted)
    }
}
