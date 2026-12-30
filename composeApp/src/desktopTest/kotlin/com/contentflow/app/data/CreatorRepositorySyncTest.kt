package com.contentflow.app.data

import com.contentflow.app.data.repository.CreatorRepositoryImpl
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.NoteType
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CreatorRepositorySyncTest {

    private fun createEnv(cloudConfigured: Boolean = true): Pair<CreatorRepositoryImpl, FakeCloudSyncService> {
        val cloud = FakeCloudSyncService(cloudConfigured = cloudConfigured)
        val repo = CreatorRepositoryImpl(
            scriptDao = FakeScriptDao(),
            captionDao = FakeCaptionDao(),
            hashtagDao = FakeHashtagDao(),
            noteDao = FakeNoteDao(),
            linkDao = FakeLinkDao(),
            reminderScheduler = FakeReminderScheduler(),
            cloudSyncService = cloud,
            settingsStore = FakePrompterSettingsStore()
        )
        return repo to cloud
    }

    private fun newScript(
        id: String = "scr_test_1",
        title: String = "Test Reel",
        platform: PlatformType = PlatformType.INSTAGRAM,
        status: ScriptStatus = ScriptStatus.READY_TO_RECORD
    ) = Script(
        id = id,
        title = title,
        description = "Short description",
        body = "Script body content",
        status = status,
        platform = platform,
        category = ScriptCategory.TECH,
        editorName = "",
        publishingDateMillis = null,
        reminderEnabled = false,
        isFavorite = false,
        instagramCaption = "",
        youtubeDescription = "",
        hashtags = "#tech",
        links = "",
        voiceOverNotes = "",
        thumbnailIdea = "",
        createdAtMillis = 1000L,
        updatedAtMillis = 1000L
    )

    @Test
    fun saveScriptOfflineMarksPendingAndSyncPendingUploadsWhenOnline() = runBlocking {
        val (repo, cloud) = createEnv(cloudConfigured = false)
        val saved = repo.saveScript(newScript())

        assertNull(saved.syncedAtMillis)
        assertEquals(1, repo.observePendingSyncCount().first())
        assertTrue(cloud.cloudScripts.isEmpty())

        cloud.cloudConfigured = true
        val report = repo.syncPendingScriptsIfNeeded()
        assertNotNull(report)
        assertTrue(report.isSuccess)
        assertEquals(1, report.getOrThrow().pushedCount)
        assertNotNull(cloud.cloudScripts[saved.id])
        assertEquals(0, repo.observePendingSyncCount().first())
    }

    @Test
    fun saveScriptRetriesAutomaticallyWhenFirstCloudAttemptFails() = runBlocking {
        val (repo, cloud) = createEnv(cloudConfigured = true)
        cloud.failNextScriptSyncCount = 1

        val saved = repo.saveScript(newScript(id = "scr_retry"))
        // Wait past the 2.5s retry delay inside CreatorRepositoryImpl.syncScriptWithRetry
        var attempts = 0
        while (cloud.cloudScripts["scr_retry"] == null && attempts < 40) {
            delay(150L)
            attempts++
        }

        assertNotNull(cloud.cloudScripts[saved.id], "Script should sync after automatic retry")
        assertTrue(cloud.scriptSyncAttempts >= 2)
        assertEquals(0, repo.observePendingSyncCount().first())
    }

    @Test
    fun deletedScriptIsNotResurrectedDuringCloudSync() = runBlocking {
        val cloud = FakeCloudSyncService(cloudConfigured = true)
        val settingsStore = FakePrompterSettingsStore()
        val scriptDao = FakeScriptDao()
        val repo = CreatorRepositoryImpl(
            scriptDao = scriptDao,
            captionDao = FakeCaptionDao(),
            hashtagDao = FakeHashtagDao(),
            noteDao = FakeNoteDao(),
            linkDao = FakeLinkDao(),
            reminderScheduler = FakeReminderScheduler(),
            cloudSyncService = cloud,
            settingsStore = settingsStore
        )

        val script = newScript(id = "scr_del")
        cloud.cloudScripts[script.id] = script
        repo.syncAllWithCloud()
        assertNotNull(repo.getScriptById(script.id))

        // Delete fails on cloud initially -> queued in PendingCloudDelete
        cloud.failDeletes = true
        repo.deleteScript(script.id)
        assertNull(repo.getScriptById(script.id))
        assertEquals(1, settingsStore.current().pendingCloudDeletes.size)

        // Sync while delete still fails -> remote copy must NOT come back locally
        repo.syncAllWithCloud()
        assertNull(repo.getScriptById(script.id))

        // Cloud delete succeeds -> queue cleared and cloud copy removed
        cloud.failDeletes = false
        repo.syncAllWithCloud()
        assertTrue(settingsStore.current().pendingCloudDeletes.isEmpty())
        assertFalse(cloud.cloudScripts.containsKey(script.id))
    }

    @Test
    fun markAndUnmarkScriptSentUpdatesSentTimestamp() = runBlocking {
        val (repo, _) = createEnv(cloudConfigured = false)
        val saved = repo.saveScript(newScript(id = "scr_sent"))

        repo.markScriptSent(saved.id, sentAtMillis = 42_000L)
        val marked = repo.getScriptById(saved.id)!!
        assertEquals(42_000L, marked.sentAtMillis)
        assertTrue(marked.isSentOrUsed)

        repo.unmarkScriptSent(saved.id)
        val unmarked = repo.getScriptById(saved.id)!!
        assertNull(unmarked.sentAtMillis)
        assertFalse(unmarked.isSentOrUsed)
    }

    @Test
    fun convertNoteToScriptCreatesScriptAndLinksNote() = runBlocking {
        val (repo, _) = createEnv(cloudConfigured = false)
        val note = CreatorNote(
            id = "note_1",
            title = "AI Editing Hook",
            content = "Start with a 3-second visual surprise",
            type = NoteType.CONTENT_IDEA,
            platform = PlatformType.YOUTUBE,
            isPinned = true,
            createdAtMillis = 100L,
            updatedAtMillis = 100L
        )
        repo.saveNote(note)
        val created = repo.convertNoteToScript(note)

        assertEquals("AI Editing Hook", created.title)
        assertEquals(PlatformType.YOUTUBE, created.platform)
        val notes = repo.observeNotes().first()
        assertEquals(created.id, notes.first { it.id == note.id }.linkedScriptId)
    }

    @Test
    fun cloudPullPreservesLocalRecordedVideoUriWhenRemoteBlank() = runBlocking {
        val (repo, cloud) = createEnv(cloudConfigured = true)
        val local = repo.saveScript(
            newScript(id = "scr_vid").copy(recordedVideoUri = "content://media/external/video/media/99")
        )
        // Wait for initial background saveScript sync before simulating remote edit
        var checks = 0
        while (cloud.cloudScripts[local.id] == null && checks < 20) {
            delay(50L)
            checks++
        }
        // Simulate remote script updated on another device without local gallery URI
        cloud.cloudScripts[local.id] = local.copy(
            title = "Updated Title Remotely",
            recordedVideoUri = "",
            updatedAtMillis = local.updatedAtMillis + 5_000L
        )

        val report = repo.syncAllWithCloud()
        assertTrue(report.isSuccess)
        val merged = repo.getScriptById(local.id)!!
        assertEquals("Updated Title Remotely", merged.title)
        assertEquals("content://media/external/video/media/99", merged.recordedVideoUri)
    }

    @Test
    fun clearSyncQueueOnSignOutClearsPendingDeletesAndStatus() = runBlocking {
        val cloud = FakeCloudSyncService(cloudConfigured = true)
        val settingsStore = FakePrompterSettingsStore()
        val repo = CreatorRepositoryImpl(
            scriptDao = FakeScriptDao(),
            captionDao = FakeCaptionDao(),
            hashtagDao = FakeHashtagDao(),
            noteDao = FakeNoteDao(),
            linkDao = FakeLinkDao(),
            reminderScheduler = FakeReminderScheduler(),
            cloudSyncService = cloud,
            settingsStore = settingsStore
        )

        val saved = repo.saveScript(newScript(id = "scr_signout"))
        cloud.failDeletes = true
        repo.deleteScript(saved.id)
        assertEquals(1, settingsStore.current().pendingCloudDeletes.size)

        repo.clearSyncQueueOnSignOut()
        assertTrue(settingsStore.current().pendingCloudDeletes.isEmpty())
    }

    @Test
    fun prepareForAccountSessionIsolatesDifferentUsersLocalData() = runBlocking {
        val cloud = FakeCloudSyncService(cloudConfigured = true)
        val settingsStore = FakePrompterSettingsStore()
        val reminders = FakeReminderScheduler()
        val repo = CreatorRepositoryImpl(
            scriptDao = FakeScriptDao(),
            captionDao = FakeCaptionDao(),
            hashtagDao = FakeHashtagDao(),
            noteDao = FakeNoteDao(),
            linkDao = FakeLinkDao(),
            reminderScheduler = reminders,
            cloudSyncService = cloud,
            settingsStore = settingsStore
        )

        repo.prepareForAccountSession("uid_user_a")
        repo.saveScript(
            newScript(id = "scr_a").copy(
                publishingDateMillis = 99_999_999_999L,
                reminderEnabled = true
            )
        )
        assertNotNull(repo.getScriptById("scr_a"))

        // Switching to a different UID automatically clears User A's local data & reminders
        repo.prepareForAccountSession("uid_user_b")
        assertNull(repo.getScriptById("scr_a"))
        assertEquals("uid_user_b", settingsStore.current().lastSyncedUserUid)
        assertTrue(reminders.cancelled.contains("scr_a"))
    }

    @Test
    fun toggleScriptPinOrdersPinnedScriptsFirst() = runBlocking {
        val (repo, _) = createEnv(cloudConfigured = false)
        repo.saveScript(newScript(id = "scr_1").copy(title = "Zebra", isPinned = false))
        delay(5L)
        repo.saveScript(newScript(id = "scr_2").copy(title = "Alpha", isPinned = false))

        // Before pinning, newer updated script comes first
        assertEquals(listOf("scr_2", "scr_1"), repo.observeAllScripts().first().map { it.id })

        // After pinning the older script, it stays at the top
        repo.toggleScriptPin("scr_1")
        assertEquals(listOf("scr_1", "scr_2"), repo.observeAllScripts().first().map { it.id })
        assertTrue(repo.getScriptById("scr_1")!!.isPinned)
    }
}
