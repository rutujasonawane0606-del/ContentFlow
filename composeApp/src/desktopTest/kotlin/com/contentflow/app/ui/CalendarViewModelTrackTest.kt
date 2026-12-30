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
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.ui.calendar.CalendarViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CalendarViewModelTrackTest {

    private fun makeScript(
        id: String,
        platform: PlatformType,
        category: ScriptCategory,
        status: ScriptStatus,
        publishingDateMillis: Long? = null,
        sentAtMillis: Long? = null
    ) = Script(
        id = id,
        title = "Title $id",
        description = "",
        body = "Body $id",
        status = status,
        platform = platform,
        category = category,
        editorName = "",
        publishingDateMillis = publishingDateMillis,
        reminderEnabled = false,
        isFavorite = false,
        instagramCaption = "",
        youtubeDescription = "",
        hashtags = "",
        links = "",
        voiceOverNotes = "",
        thumbnailIdea = "",
        createdAtMillis = PlatformTime.currentTimeMillis(),
        updatedAtMillis = PlatformTime.currentTimeMillis(),
        sentAtMillis = sentAtMillis
    )

    @Test
    fun trackSummaryCountsAllScriptsPerPlatformAndSentStatus() = runBlocking {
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

        val now = PlatformTime.currentTimeMillis()
        // Instagram: 3 total -> 1 sent, 1 scheduled pending, 1 ready unscheduled
        repo.saveScript(makeScript("ig1", PlatformType.INSTAGRAM, ScriptCategory.TECH, ScriptStatus.PUBLISHED, now, sentAtMillis = now))
        repo.saveScript(makeScript("ig2", PlatformType.INSTAGRAM, ScriptCategory.TECH, ScriptStatus.SCHEDULED, now + 86_400_000L))
        repo.saveScript(makeScript("ig3", PlatformType.INSTAGRAM, ScriptCategory.VLOG, ScriptStatus.READY_TO_RECORD, null))

        // YouTube: 2 total -> 1 sent, 1 draft
        repo.saveScript(makeScript("yt1", PlatformType.YOUTUBE, ScriptCategory.TECH, ScriptStatus.PUBLISHED, null, sentAtMillis = now))
        repo.saveScript(makeScript("yt2", PlatformType.YOUTUBE, ScriptCategory.TUTORIAL, ScriptStatus.DRAFT, null))

        val viewModel = CalendarViewModel(repo)
        val state = viewModel.uiState.first { it.allTimeTrackSummary.totalScripts == 5 }

        val summary = state.allTimeTrackSummary
        assertEquals(5, summary.totalScripts)
        assertEquals(2, summary.sentCount)
        assertEquals(1, summary.scheduledPendingCount)
        assertEquals(2, summary.readyOrDraftCount)
        assertEquals(1, summary.readyToScheduleCount)
        assertEquals("Tech", summary.topCategoryLabel)
        assertEquals(3, summary.topCategoryCount)

        val igStat = summary.platformBreakdown.firstOrNull { it.platform == PlatformType.INSTAGRAM }
        assertNotNull(igStat)
        assertEquals(3, igStat.totalCount)
        assertEquals(1, igStat.sentCount)
        assertEquals(1, igStat.scheduledPendingCount)
        assertEquals(1, igStat.readyOrDraftCount)

        val ytStat = summary.platformBreakdown.firstOrNull { it.platform == PlatformType.YOUTUBE }
        assertNotNull(ytStat)
        assertEquals(2, ytStat.totalCount)
        assertEquals(1, ytStat.sentCount)

        // Filter to YouTube only
        viewModel.selectPlatform(PlatformType.YOUTUBE)
        var filteredState = viewModel.uiState.value
        var attempts = 0
        while (filteredState.selectedPlatform != PlatformType.YOUTUBE && attempts < 20) {
            delay(50L)
            filteredState = viewModel.uiState.value
            attempts++
        }
        assertEquals(2, filteredState.allTimeTrackSummary.totalScripts)
        assertEquals(1, filteredState.allTimeTrackSummary.sentCount)
    }
}
