package com.contentflow.app.ui.scripts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScriptsUiState(
    val searchQuery: String = "",
    val selectedCategory: ScriptCategory? = null,
    val selectedStatus: ScriptStatus? = null,
    val selectedPlatform: PlatformType? = null,
    val favoritesOnly: Boolean = false,
    val scripts: List<Script> = emptyList()
)

class ScriptsViewModel(
    private val repository: CreatorRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<ScriptCategory?>(null)
    private val selectedStatus = MutableStateFlow<ScriptStatus?>(null)
    private val selectedPlatform = MutableStateFlow<PlatformType?>(null)
    private val favoritesOnly = MutableStateFlow(false)

    val uiState: StateFlow<ScriptsUiState> = combine(
        repository.observeAllScripts(),
        searchQuery,
        selectedCategory,
        selectedStatus,
        combine(selectedPlatform, favoritesOnly) { p, f -> p to f }
    ) { allScripts, query, category, status, (platform, favOnly) ->
        val normalizedQuery = query.trim().lowercase()
        val filtered = allScripts.filter { script ->
            val matchesQuery = normalizedQuery.isEmpty() ||
                script.title.lowercase().contains(normalizedQuery) ||
                script.description.lowercase().contains(normalizedQuery) ||
                script.body.lowercase().contains(normalizedQuery) ||
                script.editorName.lowercase().contains(normalizedQuery) ||
                script.hashtags.lowercase().contains(normalizedQuery)

            val matchesCategory = category == null || script.category == category
            val matchesStatus = status == null || script.status == status
            val matchesPlatform = platform == null || script.platform == platform
            val matchesFav = !favOnly || script.isFavorite

            matchesQuery && matchesCategory && matchesStatus && matchesPlatform && matchesFav
        }

        ScriptsUiState(
            searchQuery = query,
            selectedCategory = category,
            selectedStatus = status,
            selectedPlatform = platform,
            favoritesOnly = favOnly,
            scripts = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScriptsUiState()
    )

    fun setSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun selectCategory(category: ScriptCategory?) {
        selectedCategory.value = category
    }

    fun selectStatus(status: ScriptStatus?) {
        selectedStatus.value = status
    }

    fun selectPlatform(platform: PlatformType?) {
        selectedPlatform.value = platform
    }

    fun toggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun clearAllFilters() {
        selectedCategory.value = null
        selectedStatus.value = null
        selectedPlatform.value = null
        favoritesOnly.value = false
    }

    fun toggleFavorite(scriptId: String) {
        viewModelScope.launch {
            repository.toggleScriptFavorite(scriptId)
        }
    }

    fun duplicateScript(scriptId: String, onDuplicated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val created = repository.duplicateScript(scriptId)
            if (created != null) {
                onDuplicated(created.id)
            }
        }
    }

    fun deleteScript(scriptId: String) {
        viewModelScope.launch {
            repository.deleteScript(scriptId)
        }
    }
}
