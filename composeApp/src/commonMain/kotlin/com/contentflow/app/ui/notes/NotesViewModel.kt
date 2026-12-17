package com.contentflow.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.platform.IdGenerator
import com.contentflow.app.platform.PlatformTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotesUiState(
    val searchQuery: String = "",
    val selectedType: NoteType? = null,
    val notes: List<CreatorNote> = emptyList()
)

class NotesViewModel(
    private val repository: CreatorRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedType = MutableStateFlow<NoteType?>(null)

    val uiState: StateFlow<NotesUiState> = combine(
        repository.observeNotes(),
        searchQuery,
        selectedType
    ) { allNotes, query, typeFilter ->
        val q = query.trim().lowercase()
        val filtered = allNotes.filter { note ->
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q)
            val matchesType = typeFilter == null || note.type == typeFilter
            matchesQuery && matchesType
        }
        NotesUiState(
            searchQuery = query,
            selectedType = typeFilter,
            notes = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState()
    )

    fun setSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun selectType(type: NoteType?) {
        selectedType.value = type
    }

    fun saveNote(
        existing: CreatorNote?,
        title: String,
        content: String,
        type: NoteType,
        platform: PlatformType
    ) {
        viewModelScope.launch {
            val now = PlatformTime.currentTimeMillis()
            repository.saveNote(
                CreatorNote(
                    id = existing?.id ?: IdGenerator.newId("note"),
                    title = title.trim(),
                    content = content.trim(),
                    type = type,
                    platform = platform,
                    isPinned = existing?.isPinned ?: false,
                    linkedScriptId = existing?.linkedScriptId,
                    createdAtMillis = existing?.createdAtMillis ?: now,
                    updatedAtMillis = now
                )
            )
        }
    }

    fun togglePin(note: CreatorNote) {
        viewModelScope.launch {
            repository.toggleNotePin(note)
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            repository.deleteNote(id)
        }
    }

    fun convertToScript(note: CreatorNote, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val script = repository.convertNoteToScript(note)
            onCreated(script.id)
        }
    }
}
