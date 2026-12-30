package com.contentflow.app.ui

import com.contentflow.app.data.repository.CreatorRepositoryImpl
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.fakes.FakeCaptionDao
import com.contentflow.app.fakes.FakeCloudSyncService
import com.contentflow.app.fakes.FakeHashtagDao
import com.contentflow.app.fakes.FakeLinkDao
import com.contentflow.app.fakes.FakeNoteDao
import com.contentflow.app.fakes.FakePrompterSettingsStore
import com.contentflow.app.fakes.FakeReminderScheduler
import com.contentflow.app.fakes.FakeScriptDao
import com.contentflow.app.ui.scripts.ScriptSort
import com.contentflow.app.ui.scripts.ScriptsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class ScriptsViewModelPinTest {

    private fun makeScript(
        id: String,
        title: String,
        isFavorite: Boolean = false,
        isPinned: Boolean = false
    ) = Script(
        id = id,
        title = title,
        description = "",
        body = "Body $id",
        status = ScriptStatus.DRAFT,
        platform = PlatformType.INSTAGRAM,
        category = ScriptCategory.TUTORIAL,
        editorName = "",
        publishingDateMillis = null,
        reminderEnabled = false,
        isFavorite = isFavorite,
        isPinned = isPinned,
        instagramCaption = "",
        youtubeDescription = "",
        hashtags = "",
        links = "",
        voiceOverNotes = "",
        thumbnailIdea = "",
        createdAtMillis = 1_000L,
        updatedAtMillis = 1_000L
    )

    @Test
    fun pinnedScriptsAlwaysStayFirstAcrossSortModes() = runBlocking {
        val repo = CreatorRepositoryImpl(
            scriptDao = FakeScriptDao(),
            captionDao = FakeCaptionDao(),
            hashtagDao = FakeHashtagDao(),
            noteDao = FakeNoteDao(),
            linkDao = FakeLinkDao(),
            reminderScheduler = FakeReminderScheduler(),
            cloudSyncService = FakeCloudSyncService(cloudConfigured = false),
            settingsStore = FakePrompterSettingsStore()
        )

        repo.saveScript(makeScript(id = "z_pinned", title = "Zebra Guide", isFavorite = false, isPinned = true))
        delay(5L)
        repo.saveScript(makeScript(id = "a_fav", title = "Alpha Hook", isFavorite = true, isPinned = false))
        delay(5L)
        repo.saveScript(makeScript(id = "m_plain", title = "Mid Script", isFavorite = false, isPinned = false))

        val viewModel = ScriptsViewModel(repo)
        val initial = viewModel.uiState.first { it.scripts.size == 3 }
        assertEquals(listOf("z_pinned", "m_plain", "a_fav"), initial.scripts.map { it.id })

        viewModel.selectSort(ScriptSort.TITLE_ASC)
        val byTitle = viewModel.uiState.first { it.sortOption == ScriptSort.TITLE_ASC && it.scripts.size == 3 }
        assertEquals(listOf("z_pinned", "a_fav", "m_plain"), byTitle.scripts.map { it.id })

        viewModel.selectSort(ScriptSort.FAVORITES_FIRST)
        val byFav = viewModel.uiState.first { it.sortOption == ScriptSort.FAVORITES_FIRST && it.scripts.size == 3 }
        assertEquals(listOf("z_pinned", "a_fav", "m_plain"), byFav.scripts.map { it.id })
    }
}
