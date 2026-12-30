package com.contentflow.app.ui.captions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.LinkCategory
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.platform.ClipboardHelper
import com.contentflow.app.platform.IdGenerator
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.platform.ShareHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CaptionHashtagUiState(
    val activeTab: Int = 0, // 0 = Captions, 1 = Links, 2 = Hashtag Groups
    val searchQuery: String = "",
    val selectedPlatform: PlatformType? = null,
    val availablePlatforms: List<PlatformType> = listOf(PlatformType.INSTAGRAM, PlatformType.YOUTUBE),
    val selectedLinkCategory: LinkCategory? = null,
    val availableLinkCategories: List<LinkCategory> = LinkCategory.entries,
    val captions: List<CaptionTemplate> = emptyList(),
    val links: List<CreatorLink> = emptyList(),
    val hashtagGroups: List<HashtagGroup> = emptyList(),
    val selectedBundleLinkIds: Set<String> = emptySet()
)

class CaptionHashtagViewModel(
    private val repository: CreatorRepository,
    private val clipboardHelper: ClipboardHelper,
    private val shareHelper: ShareHelper
) : ViewModel() {

    private val activeTab = MutableStateFlow(0)
    private val searchQuery = MutableStateFlow("")
    private val selectedPlatform = MutableStateFlow<PlatformType?>(null)
    private val selectedLinkCategory = MutableStateFlow<LinkCategory?>(null)
    private val selectedBundleIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<CaptionHashtagUiState> = combine(
        repository.observeCaptions(),
        repository.observeLinks(),
        repository.observeHashtagGroups(),
        combine(activeTab, searchQuery) { t, q -> t to q },
        combine(selectedPlatform, selectedLinkCategory, selectedBundleIds) { p, c, b -> Triple(p, c, b) }
    ) { captions, links, groups, (tab, query), (platformFilter, linkCatFilter, bundleIds) ->
        val q = query.trim().lowercase()
        val platforms = (listOf(PlatformType.INSTAGRAM, PlatformType.YOUTUBE) + captions.map { it.platform }).distinct()

        val filteredCaptions = captions.filter { item ->
            val matchesQuery = q.isEmpty() || item.title.lowercase().contains(q) || item.content.lowercase().contains(q)
            val matchesPlatform = platformFilter == null || item.platform == platformFilter || item.platform == PlatformType.BOTH
            matchesQuery && matchesPlatform
        }

        val filteredLinks = links.filter { link ->
            val matchesQuery = q.isEmpty() ||
                link.title.lowercase().contains(q) ||
                link.url.lowercase().contains(q) ||
                link.note.lowercase().contains(q)
            val matchesCategory = linkCatFilter == null || link.category == linkCatFilter
            matchesQuery && matchesCategory
        }

        val filteredGroups = groups.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.hashtags.lowercase().contains(q)
        }

        val linkCategories = (LinkCategory.entries + links.map { it.category }).distinct()
        val existingIds = links.map { it.id }.toSet()

        CaptionHashtagUiState(
            activeTab = tab,
            searchQuery = query,
            selectedPlatform = platformFilter,
            availablePlatforms = platforms,
            selectedLinkCategory = linkCatFilter,
            availableLinkCategories = linkCategories,
            captions = filteredCaptions,
            links = filteredLinks,
            hashtagGroups = filteredGroups,
            selectedBundleLinkIds = bundleIds.intersect(existingIds)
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

    fun selectPlatform(platform: PlatformType?) {
        selectedPlatform.value = platform
    }

    fun selectLinkCategory(category: LinkCategory?) {
        selectedLinkCategory.value = category
    }

    fun copyToClipboard(label: String, text: String) {
        clipboardHelper.copyText(label, text)
    }

    fun openUrl(url: String) {
        shareHelper.openUrl(url)
    }

    fun toggleBundleSelection(id: String) {
        selectedBundleIds.value = if (id in selectedBundleIds.value) {
            selectedBundleIds.value - id
        } else {
            selectedBundleIds.value + id
        }
    }

    fun clearBundleSelection() {
        selectedBundleIds.value = emptySet()
    }

    fun copySelectedBundle(): Int {
        val current = uiState.value
        val selected = current.links.filter { it.id in current.selectedBundleLinkIds }
        if (selected.isEmpty()) return 0
        val bundleText = selected.joinToString("\n") { it.formatForCopy() }
        clipboardHelper.copyText("Studio Links Bundle", bundleText)
        return selected.size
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

    fun saveLink(
        existingId: String?,
        title: String,
        url: String,
        note: String,
        category: LinkCategory,
        isFavorite: Boolean = false
    ) {
        viewModelScope.launch {
            repository.saveLink(
                CreatorLink(
                    id = existingId ?: IdGenerator.newId("lnk"),
                    title = title.trim(),
                    url = url.trim(),
                    note = note.trim(),
                    category = category,
                    isFavorite = isFavorite,
                    updatedAtMillis = PlatformTime.currentTimeMillis()
                )
            )
        }
    }

    fun toggleLinkFavorite(link: CreatorLink) {
        viewModelScope.launch {
            repository.toggleLinkFavorite(link)
        }
    }

    fun deleteLink(id: String) {
        selectedBundleIds.value = selectedBundleIds.value - id
        viewModelScope.launch {
            repository.deleteLink(id)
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
