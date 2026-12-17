package com.contentflow.app.ui.captions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.platform.ClipboardHelper
import com.contentflow.app.platform.IdGenerator
import com.contentflow.app.platform.PlatformTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CaptionHashtagUiState(
    val activeTab: Int = 0, // 0 = Instagram Captions, 1 = YouTube Descriptions, 2 = Hashtag Groups
    val searchQuery: String = "",
    val instagramCaptions: List<CaptionTemplate> = emptyList(),
    val youtubeDescriptions: List<CaptionTemplate> = emptyList(),
    val hashtagGroups: List<HashtagGroup> = emptyList()
)

class CaptionHashtagViewModel(
    private val repository: CreatorRepository,
    private val clipboardHelper: ClipboardHelper
) : ViewModel() {

    private val activeTab = MutableStateFlow(0)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<CaptionHashtagUiState> = combine(
        repository.observeCaptions(),
        repository.observeHashtagGroups(),
        activeTab,
        searchQuery
    ) { captions, groups, tab, query ->
        val q = query.trim().lowercase()
        val filteredCaptions = captions.filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }
        val filteredGroups = groups.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.hashtags.lowercase().contains(q)
        }

        CaptionHashtagUiState(
            activeTab = tab,
            searchQuery = query,
            instagramCaptions = filteredCaptions.filter {
                it.platform == PlatformType.INSTAGRAM || it.platform == PlatformType.BOTH
            },
            youtubeDescriptions = filteredCaptions.filter {
                it.platform == PlatformType.YOUTUBE || it.platform == PlatformType.BOTH
            },
            hashtagGroups = filteredGroups
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CaptionHashtagUiState()
    )

    fun selectTab(tab: Int) {
        activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun copyToClipboard(label: String, text: String) {
        clipboardHelper.copyText(label, text)
    }

    fun saveCaption(existingId: String?, title: String, content: String, platform: PlatformType) {
        viewModelScope.launch {
            repository.saveCaption(
                CaptionTemplate(
                    id = existingId ?: IdGenerator.newId("cap"),
                    title = title.trim(),
                    platform = platform,
                    content = content.trim(),
                    isFavorite = false,
                    updatedAtMillis = PlatformTime.currentTimeMillis()
                )
            )
        }
    }

    fun toggleCaptionFavorite(caption: CaptionTemplate) {
        viewModelScope.launch {
            repository.toggleCaptionFavorite(caption)
        }
    }

    fun deleteCaption(id: String) {
        viewModelScope.launch {
            repository.deleteCaption(id)
        }
    }

    fun saveHashtagGroup(existingId: String?, name: String, category: ScriptCategory, hashtags: String) {
        viewModelScope.launch {
            repository.saveHashtagGroup(
                HashtagGroup(
                    id = existingId ?: IdGenerator.newId("tag"),
                    name = name.trim(),
                    category = category,
                    hashtags = hashtags.trim(),
                    updatedAtMillis = PlatformTime.currentTimeMillis()
                )
            )
        }
    }

    fun deleteHashtagGroup(id: String) {
        viewModelScope.launch {
            repository.deleteHashtagGroup(id)
        }
    }
}
