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

enum class SentFilter(val label: String) {
    ALL("All"),
    PENDING("Not Sent"),
    SENT_USED("Sent")
}

enum class ScriptSort(val label: String, val shortLabel: String) {
    UPDATED_DESC("Recently Updated", "Recent"),
    PUBLISH_SOONEST("Publish Date (Soonest)", "Due Soon"),
    TITLE_ASC("Title A–Z", "A–Z"),
    FAVORITES_FIRST("Favorites First", "Favorites")
}

data class ScriptsUiState(
    val searchQuery: String = "",
    val selectedCategory: ScriptCategory? = null,
    val selectedStatus: ScriptStatus? = null,
    val selectedPlatform: PlatformType? = null,
    val sentFilter: SentFilter = SentFilter.ALL,
    val sortOption: ScriptSort = ScriptSort.UPDATED_DESC,
    val availablePlatforms: List<PlatformType> = listOf(PlatformType.INSTAGRAM, PlatformType.YOUTUBE),
    val availableCategories: List<ScriptCategory> = ScriptCategory.entries,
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
    private val sentFilter = MutableStateFlow(SentFilter.ALL)
    private val sortOption = MutableStateFlow(ScriptSort.UPDATED_DESC)
    private val favoritesOnly = MutableStateFlow(false)

    val uiState: StateFlow<ScriptsUiState> = combine(
        repository.observeAllScripts(),
        combine(searchQuery, sortOption) { q, sort -> q to sort },
        selectedCategory,
        selectedStatus,
        combine(selectedPlatform, favoritesOnly, sentFilter) { p, f, s -> Triple(p, f, s) }
    ) { allScripts, (query, activeSort), category, status, (platform, favOnly, activeSentFilter) ->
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
            val matchesSent = when (activeSentFilter) {
                SentFilter.ALL -> true
                SentFilter.PENDING -> !script.isSentOrUsed
                SentFilter.SENT_USED -> script.isSentOrUsed
            }

            matchesQuery && matchesCategory && matchesStatus && matchesPlatform && matchesFav && matchesSent
        }

        val sorted = when (activeSort) {
            ScriptSort.UPDATED_DESC -> filtered.sortedWith(
                compareByDescending<Script> { it.isPinned }
                    .thenByDescending { it.updatedAtMillis }
            )
            ScriptSort.PUBLISH_SOONEST -> filtered.sortedWith(
                compareByDescending<Script> { it.isPinned }
                    .thenBy { it.publishingDateMillis == null }
                    .thenBy { it.publishingDateMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.updatedAtMillis }
            )
            ScriptSort.TITLE_ASC -> filtered.sortedWith(
                compareByDescending<Script> { it.isPinned }
                    .thenBy { it.title.trim().ifBlank { "Untitled Script" }.lowercase() }
                    .thenByDescending { it.updatedAtMillis }
            )
            ScriptSort.FAVORITES_FIRST -> filtered.sortedWith(
                compareByDescending<Script> { it.isPinned }
                    .thenByDescending { it.isFavorite }
                    .thenByDescending { it.updatedAtMillis }
            )
        }

        val platforms = (listOf(PlatformType.INSTAGRAM, PlatformType.YOUTUBE) + allScripts.map { it.platform }).distinct()
        val categories = (ScriptCategory.entries + allScripts.map { it.category }).distinct()

        ScriptsUiState(
            searchQuery = query,
            selectedCategory = category,
            selectedStatus = status,
            selectedPlatform = platform,
            sentFilter = activeSentFilter,
            sortOption = activeSort,
            availablePlatforms = platforms,
            availableCategories = categories,
            favoritesOnly = favOnly,
            scripts = sorted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScriptsUiState()
    )

    fun selectSort(sort: ScriptSort) {
        sortOption.value = sort
    }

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

    fun selectSentFilter(filter: SentFilter) {
        sentFilter.value = filter
    }

    fun toggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun clearAllFilters() {
        selectedCategory.value = null
        selectedStatus.value = null
        selectedPlatform.value = null
        sentFilter.value = SentFilter.ALL
        favoritesOnly.value = false
    }

    fun toggleSentUsed(script: Script) {
        viewModelScope.launch {
            if (script.sentAtMillis != null) {
                repository.unmarkScriptSent(script.id)
            } else {
                repository.markScriptSent(script.id)
            }
        }
    }

    fun updateScriptStatus(script: Script, status: ScriptStatus) {
        if (script.status == status) return
        viewModelScope.launch {
            repository.saveScript(script.copy(status = status))
        }
    }

    fun toggleFavorite(scriptId: String) {
        viewModelScope.launch {
            repository.toggleScriptFavorite(scriptId)
        }
    }

    fun togglePin(scriptId: String) {
        viewModelScope.launch {
            repository.toggleScriptPin(scriptId)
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

    fun restoreScript(script: Script) {
        viewModelScope.launch {
            repository.saveScript(script)
        }
    }
}
