package com.contentflow.app.data.repository

import com.contentflow.app.data.local.SeedDataInitializer
import com.contentflow.app.data.local.dao.CaptionDao
import com.contentflow.app.data.local.dao.HashtagDao
import com.contentflow.app.data.local.dao.NoteDao
import com.contentflow.app.data.local.dao.ScriptDao
import com.contentflow.app.data.local.toDomain
import com.contentflow.app.data.local.toEntity
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.DashboardSummary
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.domain.model.SyncReport
import com.contentflow.app.platform.CloudSyncService
import com.contentflow.app.platform.IdGenerator
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.platform.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

class CreatorRepositoryImpl(
    private val scriptDao: ScriptDao,
    private val captionDao: CaptionDao,
    private val hashtagDao: HashtagDao,
    private val noteDao: NoteDao,
    private val seedDataInitializer: SeedDataInitializer,
    private val reminderScheduler: ReminderScheduler,
    private val cloudSyncService: CloudSyncService
) : CreatorRepository {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun observeAllScripts(): Flow<List<Script>> {
        return scriptDao.observeAll()
            .onStart { seedDataInitializer.ensureSeeded() }
            .map { entities -> entities.map { it.toDomain() } }
    }

    override fun observeDashboardSummary(): Flow<DashboardSummary> {
        return observeAllScripts().map { scripts ->
            val todayStart = PlatformTime.startOfTodayMillis()
            val statusCounts = ScriptStatus.entries.associateWith { status ->
                scripts.count { it.status == status }
            }
            val upcoming = scripts
                .filter { script ->
                    val pubDate = script.publishingDateMillis
                    pubDate != null && pubDate >= todayStart && script.status != ScriptStatus.PUBLISHED
                }
                .sortedBy { it.publishingDateMillis }
            val missedCount = scripts.count { script ->
                val pubDate = script.publishingDateMillis
                pubDate != null && pubDate < todayStart && script.status != ScriptStatus.PUBLISHED
            }

            DashboardSummary(
                totalScripts = scripts.size,
                draftScripts = statusCounts[ScriptStatus.DRAFT] ?: 0,
                readyToRecordScripts = statusCounts[ScriptStatus.READY_TO_RECORD] ?: 0,
                publishedScripts = statusCounts[ScriptStatus.PUBLISHED] ?: 0,
                upcomingContentCount = upcoming.size,
                missedContentCount = missedCount,
                statusCounts = statusCounts,
                recentScripts = scripts.take(6),
                upcomingScripts = upcoming.take(5)
            )
        }
    }

    override fun observeScript(id: String): Flow<Script?> {
        return scriptDao.observeById(id).map { it?.toDomain() }
    }

    override suspend fun getScriptById(id: String): Script? {
        seedDataInitializer.ensureSeeded()
        return scriptDao.getById(id)?.toDomain()
    }

    override suspend fun saveScript(script: Script): Script {
        val now = PlatformTime.currentTimeMillis()
        val normalized = script.copy(
            id = script.id.ifBlank { IdGenerator.newId("scr") },
            createdAtMillis = if (script.createdAtMillis == 0L) now else script.createdAtMillis,
            updatedAtMillis = now
        )
        scriptDao.upsert(normalized.toEntity())
        syncReminder(normalized)
        syncScope.launch {
            if (cloudSyncService.syncScript(normalized)) {
                scriptDao.upsert(normalized.copy(syncedAtMillis = PlatformTime.currentTimeMillis()).toEntity())
            }
        }
        return normalized
    }

    override suspend fun deleteScript(id: String) {
        scriptDao.deleteById(id)
        reminderScheduler.cancelReminder(id)
        syncScope.launch {
            cloudSyncService.deleteScript(id)
        }
    }

    override suspend fun duplicateScript(id: String): Script? {
        val existing = scriptDao.getById(id)?.toDomain() ?: return null
        val now = PlatformTime.currentTimeMillis()
        val copyTitle = if (existing.title.isBlank()) "Untitled Script (Copy)" else "${existing.title} (Copy)"
        val duplicated = existing.copy(
            id = IdGenerator.newId("scr"),
            title = copyTitle,
            status = ScriptStatus.DRAFT,
            isFavorite = false,
            reminderEnabled = false,
            createdAtMillis = now,
            updatedAtMillis = now,
            syncedAtMillis = null
        )
        scriptDao.upsert(duplicated.toEntity())
        syncScope.launch { cloudSyncService.syncScript(duplicated) }
        return duplicated
    }

    override suspend fun toggleScriptFavorite(id: String) {
        val existing = scriptDao.getById(id)?.toDomain() ?: return
        saveScript(existing.copy(isFavorite = !existing.isFavorite))
    }

    override fun observeCaptions(): Flow<List<CaptionTemplate>> {
        return captionDao.observeAll()
            .onStart { seedDataInitializer.ensureSeeded() }
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveCaption(caption: CaptionTemplate) {
        val now = PlatformTime.currentTimeMillis()
        val normalized = caption.copy(
            id = caption.id.ifBlank { IdGenerator.newId("cap") },
            updatedAtMillis = now
        )
        captionDao.upsert(normalized.toEntity())
        syncScope.launch { cloudSyncService.syncCaption(normalized) }
    }

    override suspend fun deleteCaption(id: String) {
        captionDao.deleteById(id)
    }

    override suspend fun toggleCaptionFavorite(caption: CaptionTemplate) {
        saveCaption(caption.copy(isFavorite = !caption.isFavorite))
    }

    override fun observeHashtagGroups(): Flow<List<HashtagGroup>> {
        return hashtagDao.observeAll()
            .onStart { seedDataInitializer.ensureSeeded() }
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveHashtagGroup(group: HashtagGroup) {
        val now = PlatformTime.currentTimeMillis()
        val normalized = group.copy(
            id = group.id.ifBlank { IdGenerator.newId("tag") },
            updatedAtMillis = now
        )
        hashtagDao.upsert(normalized.toEntity())
        syncScope.launch { cloudSyncService.syncHashtagGroup(normalized) }
    }

    override suspend fun deleteHashtagGroup(id: String) {
        hashtagDao.deleteById(id)
    }

    override fun observeNotes(): Flow<List<CreatorNote>> {
        return noteDao.observeAll()
            .onStart { seedDataInitializer.ensureSeeded() }
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveNote(note: CreatorNote) {
        val now = PlatformTime.currentTimeMillis()
        val normalized = note.copy(
            id = note.id.ifBlank { IdGenerator.newId("note") },
            createdAtMillis = if (note.createdAtMillis == 0L) now else note.createdAtMillis,
            updatedAtMillis = now
        )
        noteDao.upsert(normalized.toEntity())
        syncScope.launch { cloudSyncService.syncNote(normalized) }
    }

    override suspend fun deleteNote(id: String) {
        noteDao.deleteById(id)
    }

    override suspend fun toggleNotePin(note: CreatorNote) {
        saveNote(note.copy(isPinned = !note.isPinned))
    }

    override suspend fun convertNoteToScript(note: CreatorNote): Script {
        val now = PlatformTime.currentTimeMillis()
        val newScript = Script(
            id = IdGenerator.newId("scr"),
            title = note.title.ifBlank { "New Script from Idea" },
            description = "${note.type.label} • Converted from Notes",
            body = if (note.type == NoteType.VOICE_OVER_NOTE) "" else note.content,
            status = ScriptStatus.DRAFT,
            platform = note.platform,
            category = if (note.type == NoteType.TRENDING_TOPIC) ScriptCategory.TRENDING else ScriptCategory.OTHER,
            editorName = "",
            publishingDateMillis = null,
            reminderEnabled = false,
            isFavorite = false,
            instagramCaption = "",
            youtubeDescription = "",
            hashtags = "",
            voiceOverNotes = if (note.type == NoteType.VOICE_OVER_NOTE) note.content else "",
            thumbnailIdea = if (note.type == NoteType.THUMBNAIL_IDEA) note.content else "",
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val saved = saveScript(newScript)
        saveNote(note.copy(linkedScriptId = saved.id))
        return saved
    }

    override fun isCloudSyncConfigured(): Boolean = cloudSyncService.isCloudConfigured()

    override suspend fun syncAllWithCloud(): Result<SyncReport> {
        if (!cloudSyncService.isCloudConfigured()) {
            return Result.failure(IllegalStateException("Firebase is not configured or you are not signed in."))
        }
        return runCatching {
            val localScripts = scriptDao.getAllOnce().map { it.toDomain() }
            val localCaptions = captionDao.getAllOnce().map { it.toDomain() }
            val localTags = hashtagDao.getAllOnce().map { it.toDomain() }
            val localNotes = noteDao.getAllOnce().map { it.toDomain() }

            var pushed = 0
            localScripts.forEach { if (cloudSyncService.syncScript(it)) pushed++ }
            localCaptions.forEach { if (cloudSyncService.syncCaption(it)) pushed++ }
            localTags.forEach { if (cloudSyncService.syncHashtagGroup(it)) pushed++ }
            localNotes.forEach { if (cloudSyncService.syncNote(it)) pushed++ }

            var pulled = 0
            val bundle = cloudSyncService.fetchAllFromCloud()
            if (bundle != null) {
                val localScriptMap = localScripts.associateBy { it.id }
                val scriptsToSave = bundle.scripts.filter { remote ->
                    val local = localScriptMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (scriptsToSave.isNotEmpty()) {
                    scriptDao.upsertAll(scriptsToSave.map { it.toEntity() })
                    pulled += scriptsToSave.size
                }

                val localCapMap = localCaptions.associateBy { it.id }
                val capsToSave = bundle.captions.filter { remote ->
                    val local = localCapMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (capsToSave.isNotEmpty()) {
                    captionDao.upsertAll(capsToSave.map { it.toEntity() })
                    pulled += capsToSave.size
                }

                val localTagMap = localTags.associateBy { it.id }
                val tagsToSave = bundle.hashtagGroups.filter { remote ->
                    val local = localTagMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (tagsToSave.isNotEmpty()) {
                    hashtagDao.upsertAll(tagsToSave.map { it.toEntity() })
                    pulled += tagsToSave.size
                }

                val localNoteMap = localNotes.associateBy { it.id }
                val notesToSave = bundle.notes.filter { remote ->
                    val local = localNoteMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (notesToSave.isNotEmpty()) {
                    noteDao.upsertAll(notesToSave.map { it.toEntity() })
                    pulled += notesToSave.size
                }
            }

            SyncReport(
                pushedCount = pushed,
                pulledCount = pulled,
                timestampMillis = PlatformTime.currentTimeMillis()
            )
        }
    }

    private fun syncReminder(script: Script) {
        val pubDate = script.publishingDateMillis
        if (script.reminderEnabled && pubDate != null && script.status != ScriptStatus.PUBLISHED) {
            reminderScheduler.scheduleReminder(
                scriptId = script.id,
                title = script.title.ifBlank { "Scheduled Content" },
                platformLabel = script.platform.label,
                triggerAtMillis = pubDate
            )
        } else {
            reminderScheduler.cancelReminder(script.id)
        }
    }
}
