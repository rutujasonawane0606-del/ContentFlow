package com.contentflow.app.data.repository

import com.contentflow.app.data.local.dao.CaptionDao
import com.contentflow.app.data.local.dao.HashtagDao
import com.contentflow.app.data.local.dao.LinkDao
import com.contentflow.app.data.local.dao.NoteDao
import com.contentflow.app.data.local.dao.ScriptDao
import com.contentflow.app.data.local.toDomain
import com.contentflow.app.data.local.toEntity
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.DashboardSummary
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.PendingCloudDelete
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.domain.model.SyncReport
import com.contentflow.app.platform.CloudSyncService
import com.contentflow.app.platform.IdGenerator
import com.contentflow.app.platform.PlatformTime
import com.contentflow.app.platform.PrompterSettingsStore
import com.contentflow.app.platform.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CreatorRepositoryImpl(
    private val scriptDao: ScriptDao,
    private val captionDao: CaptionDao,
    private val hashtagDao: HashtagDao,
    private val noteDao: NoteDao,
    private val linkDao: LinkDao,
    private val reminderScheduler: ReminderScheduler,
    private val cloudSyncService: CloudSyncService,
    private val settingsStore: PrompterSettingsStore? = null
) : CreatorRepository {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cleanupMutex = Mutex()
    private val syncMutex = Mutex()
    private var legacySeedCleaned = false
    private var hasPendingNonScriptSync = false

    private suspend fun syncEntityWithRetry(syncCall: suspend () -> Boolean) {
        if (!cloudSyncService.isCloudConfigured()) {
            hasPendingNonScriptSync = true
            return
        }
        var ok = syncCall()
        if (!ok && cloudSyncService.isCloudConfigured()) {
            delay(2_500L)
            ok = syncCall()
        }
        if (!ok) {
            hasPendingNonScriptSync = true
        }
    }

    private suspend fun cleanupLegacySeedData() {
        if (legacySeedCleaned) return
        cleanupMutex.withLock {
            if (legacySeedCleaned) return
            scriptDao.deleteSeedRecords()
            captionDao.deleteSeedRecords()
            hashtagDao.deleteSeedRecords()
            noteDao.deleteSeedRecords()
            legacySeedCleaned = true
        }
    }

    override fun observeAllScripts(): Flow<List<Script>> {
        return scriptDao.observeAll()
            .onStart { cleanupLegacySeedData() }
            .map { entities -> entities.map { it.toDomain() } }
    }

    override fun observeDashboardSummary(): Flow<DashboardSummary> {
        return observeAllScripts().map { scripts ->
            val now = PlatformTime.currentTimeMillis()
            val todayStart = PlatformTime.startOfTodayMillis()
            val statusCounts = ScriptStatus.entries.associateWith { status ->
                scripts.count { it.status == status }
            }
            val upcoming = scripts
                .filter { script ->
                    val pubDate = script.publishingDateMillis
                    pubDate != null && pubDate >= now && !script.isSentOrUsed
                }
                .sortedBy { it.publishingDateMillis }
            val missedCount = scripts.count { script ->
                val pubDate = script.publishingDateMillis
                pubDate != null && pubDate < todayStart && !script.isSentOrUsed
            }
            val scheduledCount = scripts.count { script ->
                (script.publishingDateMillis != null || script.status == ScriptStatus.SCHEDULED) && !script.isSentOrUsed
            }
            val sentUsedCount = scripts.count { it.isSentOrUsed }
            val overdueCheckIn = scripts
                .filter { script ->
                    val pubDate = script.publishingDateMillis
                    pubDate != null && pubDate < now && !script.isSentOrUsed
                }
                .maxByOrNull { it.publishingDateMillis ?: 0L }

            DashboardSummary(
                totalScripts = scripts.size,
                draftScripts = statusCounts[ScriptStatus.DRAFT] ?: 0,
                readyToRecordScripts = statusCounts[ScriptStatus.READY_TO_RECORD] ?: 0,
                publishedScripts = statusCounts[ScriptStatus.PUBLISHED] ?: 0,
                scheduledScriptsCount = scheduledCount,
                sentUsedScripts = sentUsedCount,
                upcomingContentCount = upcoming.size,
                missedContentCount = missedCount,
                statusCounts = statusCounts,
                recentScripts = scripts.take(8),
                upcomingScripts = upcoming.take(5),
                overdueCheckInScript = overdueCheckIn
            )
        }
    }

    override fun observeScript(id: String): Flow<Script?> {
        return scriptDao.observeById(id).map { it?.toDomain() }
    }

    override suspend fun getScriptById(id: String): Script? {
        cleanupLegacySeedData()
        return scriptDao.getById(id)?.toDomain()
    }

    override suspend fun saveScript(script: Script): Script {
        val now = PlatformTime.currentTimeMillis()
        val normalized = script.copy(
            id = script.id.ifBlank { IdGenerator.newId("scr") },
            createdAtMillis = if (script.createdAtMillis == 0L) now else script.createdAtMillis,
            updatedAtMillis = now,
            syncedAtMillis = null
        )
        scriptDao.upsert(normalized.toEntity())
        syncReminder(normalized)
        clearPendingDelete(ENTITY_SCRIPTS, normalized.id)
        if (cloudSyncService.isCloudConfigured()) {
            syncScope.launch {
                syncScriptWithRetry(normalized)
            }
        }
        return normalized
    }

    private suspend fun syncScriptWithRetry(normalized: Script) {
        if (!cloudSyncService.isCloudConfigured()) return
        var synced = cloudSyncService.syncScript(normalized)
        if (!synced && cloudSyncService.isCloudConfigured()) {
            delay(2_500L)
            synced = cloudSyncService.syncScript(normalized)
        }
        if (synced) {
            val latest = scriptDao.getById(normalized.id)
            if (latest != null && latest.updatedAtMillis == normalized.updatedAtMillis) {
                scriptDao.upsert(latest.copy(syncedAtMillis = PlatformTime.currentTimeMillis()))
            }
        }
    }

    override suspend fun deleteScript(id: String) {
        scriptDao.deleteById(id)
        reminderScheduler.cancelReminder(id)
        recordPendingDelete(ENTITY_SCRIPTS, id)
        syncScope.launch {
            if (cloudSyncService.deleteScript(id)) {
                clearPendingDelete(ENTITY_SCRIPTS, id)
            }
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
            isPinned = false,
            reminderEnabled = false,
            createdAtMillis = now,
            updatedAtMillis = now,
            syncedAtMillis = null,
            sentAtMillis = null,
            reminderSentAtMillis = null
        )
        scriptDao.upsert(duplicated.toEntity())
        syncScope.launch { cloudSyncService.syncScript(duplicated) }
        return duplicated
    }

    override suspend fun toggleScriptFavorite(id: String) {
        val existing = scriptDao.getById(id)?.toDomain() ?: return
        saveScript(existing.copy(isFavorite = !existing.isFavorite))
    }

    override suspend fun toggleScriptPin(id: String) {
        val existing = scriptDao.getById(id)?.toDomain() ?: return
        saveScript(existing.copy(isPinned = !existing.isPinned))
    }

    override suspend fun markScriptSent(id: String, sentAtMillis: Long) {
        val existing = scriptDao.getById(id)?.toDomain() ?: return
        val updated = existing.copy(
            sentAtMillis = existing.sentAtMillis ?: sentAtMillis
        )
        saveScript(updated)
    }

    override suspend fun unmarkScriptSent(id: String) {
        val existing = scriptDao.getById(id)?.toDomain() ?: return
        saveScript(existing.copy(sentAtMillis = null))
    }

    override suspend fun markReminderDelivered(id: String, deliveredAtMillis: Long) {
        val existing = scriptDao.getById(id)?.toDomain() ?: return
        val updated = existing.copy(reminderSentAtMillis = deliveredAtMillis)
        scriptDao.upsert(updated.toEntity())
        syncScope.launch {
            if (cloudSyncService.syncScript(updated)) {
                val latest = scriptDao.getById(updated.id)
                if (latest != null && latest.updatedAtMillis == updated.updatedAtMillis) {
                    scriptDao.upsert(latest.copy(syncedAtMillis = PlatformTime.currentTimeMillis()))
                }
            }
        }
    }

    override suspend fun reschedulePendingReminders() {
        val all = scriptDao.getAllOnce().map { it.toDomain() }
        all.forEach { syncReminder(it) }
    }

    override fun observeCaptions(): Flow<List<CaptionTemplate>> {
        return captionDao.observeAll()
            .onStart { cleanupLegacySeedData() }
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveCaption(caption: CaptionTemplate) {
        val now = PlatformTime.currentTimeMillis()
        val normalized = caption.copy(
            id = caption.id.ifBlank { IdGenerator.newId("cap") },
            updatedAtMillis = now
        )
        captionDao.upsert(normalized.toEntity())
        clearPendingDelete(ENTITY_CAPTIONS, normalized.id)
        syncScope.launch { syncEntityWithRetry { cloudSyncService.syncCaption(normalized) } }
    }

    override suspend fun deleteCaption(id: String) {
        captionDao.deleteById(id)
        recordPendingDelete(ENTITY_CAPTIONS, id)
        syncScope.launch {
            if (cloudSyncService.deleteCaption(id)) {
                clearPendingDelete(ENTITY_CAPTIONS, id)
            }
        }
    }

    override suspend fun toggleCaptionFavorite(caption: CaptionTemplate) {
        saveCaption(caption.copy(isFavorite = !caption.isFavorite))
    }

    override fun observeHashtagGroups(): Flow<List<HashtagGroup>> {
        return hashtagDao.observeAll()
            .onStart { cleanupLegacySeedData() }
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveHashtagGroup(group: HashtagGroup) {
        val now = PlatformTime.currentTimeMillis()
        val normalized = group.copy(
            id = group.id.ifBlank { IdGenerator.newId("tag") },
            updatedAtMillis = now
        )
        hashtagDao.upsert(normalized.toEntity())
        clearPendingDelete(ENTITY_HASHTAGS, normalized.id)
        syncScope.launch { syncEntityWithRetry { cloudSyncService.syncHashtagGroup(normalized) } }
    }

    override suspend fun deleteHashtagGroup(id: String) {
        hashtagDao.deleteById(id)
        recordPendingDelete(ENTITY_HASHTAGS, id)
        syncScope.launch {
            if (cloudSyncService.deleteHashtagGroup(id)) {
                clearPendingDelete(ENTITY_HASHTAGS, id)
            }
        }
    }

    override fun observeNotes(): Flow<List<CreatorNote>> {
        return noteDao.observeAll()
            .onStart { cleanupLegacySeedData() }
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
        clearPendingDelete(ENTITY_NOTES, normalized.id)
        syncScope.launch { syncEntityWithRetry { cloudSyncService.syncNote(normalized) } }
    }

    override suspend fun deleteNote(id: String) {
        noteDao.deleteById(id)
        recordPendingDelete(ENTITY_NOTES, id)
        syncScope.launch {
            if (cloudSyncService.deleteNote(id)) {
                clearPendingDelete(ENTITY_NOTES, id)
            }
        }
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
            links = "",
            voiceOverNotes = if (note.type == NoteType.VOICE_OVER_NOTE) note.content else "",
            thumbnailIdea = if (note.type == NoteType.THUMBNAIL_IDEA) note.content else "",
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val saved = saveScript(newScript)
        saveNote(note.copy(linkedScriptId = saved.id))
        return saved
    }

    override fun observeLinks(): Flow<List<CreatorLink>> {
        return linkDao.observeAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun saveLink(link: CreatorLink) {
        val now = PlatformTime.currentTimeMillis()
        val normalized = link.copy(
            id = link.id.ifBlank { IdGenerator.newId("lnk") },
            updatedAtMillis = now
        )
        linkDao.upsert(normalized.toEntity())
        clearPendingDelete(ENTITY_LINKS, normalized.id)
        syncScope.launch { syncEntityWithRetry { cloudSyncService.syncLink(normalized) } }
    }

    override suspend fun deleteLink(id: String) {
        linkDao.deleteById(id)
        recordPendingDelete(ENTITY_LINKS, id)
        syncScope.launch {
            if (cloudSyncService.deleteLink(id)) {
                clearPendingDelete(ENTITY_LINKS, id)
            }
        }
    }

    override suspend fun toggleLinkFavorite(link: CreatorLink) {
        saveLink(link.copy(isFavorite = !link.isFavorite))
    }

    override fun observePendingSyncCount(): Flow<Int> =
        observeAllScripts().map { scripts -> scripts.count { it.syncedAtMillis == null } }

    override fun isCloudSyncConfigured(): Boolean = cloudSyncService.isCloudConfigured()

    override suspend fun prepareForAccountSession(uid: String) {
        val normalizedUid = uid.trim()
        if (normalizedUid.isBlank()) return
        val store = settingsStore ?: return
        val previousUid = store.settings.first().lastSyncedUserUid.trim()
        if (previousUid.isNotBlank() && previousUid != normalizedUid) {
            clearLocalDataInternal()
        }
        store.updateSettings { current ->
            if (current.lastSyncedUserUid == normalizedUid) current
            else current.copy(lastSyncedUserUid = normalizedUid)
        }
    }

    override suspend fun clearSyncQueueOnSignOut() {
        hasPendingNonScriptSync = false
        cloudSyncService.resetStatus()
        settingsStore?.updateSettings { current ->
            if (current.pendingCloudDeletes.isEmpty()) current
            else current.copy(pendingCloudDeletes = emptyList())
        }
    }

    override suspend fun clearLocalUserData() {
        clearLocalDataInternal()
        settingsStore?.updateSettings { current ->
            current.copy(pendingCloudDeletes = emptyList(), lastSyncedUserUid = "")
        }
        hasPendingNonScriptSync = false
        cloudSyncService.resetStatus()
    }

    private suspend fun clearLocalDataInternal() {
        syncMutex.withLock {
            val existingScripts = scriptDao.getAllOnce()
            existingScripts.forEach { reminderScheduler.cancelReminder(it.id) }
            scriptDao.deleteAll()
            captionDao.deleteAll()
            hashtagDao.deleteAll()
            noteDao.deleteAll()
            linkDao.deleteAll()
            settingsStore?.updateSettings { current ->
                if (current.pendingCloudDeletes.isEmpty()) current
                else current.copy(pendingCloudDeletes = emptyList())
            }
            hasPendingNonScriptSync = false
            cloudSyncService.resetStatus()
        }
    }

    override suspend fun syncPendingScriptsIfNeeded(): Result<SyncReport>? {
        if (!cloudSyncService.isCloudConfigured()) return null
        val hasUnsyncedScripts = scriptDao.getAllOnce().any { it.syncedAtMillis == null }
        val hasPendingDeletes = settingsStore?.settings?.first()?.pendingCloudDeletes?.isNotEmpty() == true
        if (!hasUnsyncedScripts && !hasPendingDeletes && !hasPendingNonScriptSync) return null
        return syncAllWithCloud()
    }

    override suspend fun syncAllWithCloud(): Result<SyncReport> = syncMutex.withLock {
        if (!cloudSyncService.isCloudConfigured()) {
            return@withLock Result.failure(IllegalStateException("Firebase is not configured or you are not signed in."))
        }
        return@withLock runCatching {
            val remainingDeletes = flushPendingDeletes()

            val localScripts = scriptDao.getAllOnce().map { it.toDomain() }
            val localCaptions = captionDao.getAllOnce().map { it.toDomain() }
            val localTags = hashtagDao.getAllOnce().map { it.toDomain() }
            val localNotes = noteDao.getAllOnce().map { it.toDomain() }
            val localLinks = linkDao.getAllOnce().map { it.toDomain() }

            val bundle = cloudSyncService.fetchAllFromCloud()
            val fetchError = if (bundle == null) cloudSyncService.lastSyncError() else null
            if (bundle == null && fetchError != null) {
                throw IllegalStateException(fetchError)
            }

            val remoteScriptMap = bundle?.scripts.orEmpty().associateBy { it.id }
            val remoteCapMap = bundle?.captions.orEmpty().associateBy { it.id }
            val remoteTagMap = bundle?.hashtagGroups.orEmpty().associateBy { it.id }
            val remoteNoteMap = bundle?.notes.orEmpty().associateBy { it.id }
            val remoteLinkMap = bundle?.links.orEmpty().associateBy { it.id }

            var pushed = 0
            var firstPushError: String? = null
            localScripts.forEach { script ->
                val remote = remoteScriptMap[script.id]
                val shouldPush = remote == null || script.updatedAtMillis > remote.updatedAtMillis
                if (shouldPush) {
                    if (cloudSyncService.syncScript(script)) {
                        pushed++
                        val latest = scriptDao.getById(script.id)
                        if (latest != null && latest.updatedAtMillis == script.updatedAtMillis) {
                            scriptDao.upsert(latest.copy(syncedAtMillis = PlatformTime.currentTimeMillis()))
                        }
                    } else if (firstPushError == null) {
                        firstPushError = cloudSyncService.lastSyncError()
                    }
                } else if (remote.updatedAtMillis == script.updatedAtMillis && script.syncedAtMillis == null) {
                    val latest = scriptDao.getById(script.id)
                    if (latest != null) {
                        scriptDao.upsert(latest.copy(syncedAtMillis = PlatformTime.currentTimeMillis()))
                    }
                }
            }
            localCaptions.forEach { cap ->
                val remote = remoteCapMap[cap.id]
                if (remote == null || cap.updatedAtMillis > remote.updatedAtMillis) {
                    if (cloudSyncService.syncCaption(cap)) pushed++
                    else if (firstPushError == null) firstPushError = cloudSyncService.lastSyncError()
                }
            }
            localTags.forEach { tag ->
                val remote = remoteTagMap[tag.id]
                if (remote == null || tag.updatedAtMillis > remote.updatedAtMillis) {
                    if (cloudSyncService.syncHashtagGroup(tag)) pushed++
                    else if (firstPushError == null) firstPushError = cloudSyncService.lastSyncError()
                }
            }
            localNotes.forEach { note ->
                val remote = remoteNoteMap[note.id]
                if (remote == null || note.updatedAtMillis > remote.updatedAtMillis) {
                    if (cloudSyncService.syncNote(note)) pushed++
                    else if (firstPushError == null) firstPushError = cloudSyncService.lastSyncError()
                }
            }
            localLinks.forEach { link ->
                val remote = remoteLinkMap[link.id]
                if (remote == null || link.updatedAtMillis > remote.updatedAtMillis) {
                    if (cloudSyncService.syncLink(link)) pushed++
                    else if (firstPushError == null) firstPushError = cloudSyncService.lastSyncError()
                }
            }

            if (firstPushError != null) {
                throw IllegalStateException(firstPushError)
            }
            var pulled = 0
            if (bundle != null) {
                val deletedScriptIds = remainingDeletes.filter { it.entityType == ENTITY_SCRIPTS }.map { it.id }.toSet()
                val deletedCaptionIds = remainingDeletes.filter { it.entityType == ENTITY_CAPTIONS }.map { it.id }.toSet()
                val deletedTagIds = remainingDeletes.filter { it.entityType == ENTITY_HASHTAGS }.map { it.id }.toSet()
                val deletedNoteIds = remainingDeletes.filter { it.entityType == ENTITY_NOTES }.map { it.id }.toSet()
                val deletedLinkIds = remainingDeletes.filter { it.entityType == ENTITY_LINKS }.map { it.id }.toSet()

                val localScriptMap = localScripts.associateBy { it.id }
                val scriptsToSave = bundle.scripts.mapNotNull { remote ->
                    if (remote.id in deletedScriptIds) return@mapNotNull null
                    val local = localScriptMap[remote.id]
                    if (local == null || remote.updatedAtMillis > local.updatedAtMillis) {
                        remote.copy(
                            recordedVideoUri = remote.recordedVideoUri.ifBlank { local?.recordedVideoUri.orEmpty() }
                        )
                    } else {
                        null
                    }
                }
                if (scriptsToSave.isNotEmpty()) {
                    scriptDao.upsertAll(scriptsToSave.map { it.toEntity() })
                    pulled += scriptsToSave.size
                }

                val localCapMap = localCaptions.associateBy { it.id }
                val capsToSave = bundle.captions.filter { remote ->
                    if (remote.id in deletedCaptionIds) return@filter false
                    val local = localCapMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (capsToSave.isNotEmpty()) {
                    captionDao.upsertAll(capsToSave.map { it.toEntity() })
                    pulled += capsToSave.size
                }

                val localTagMap = localTags.associateBy { it.id }
                val tagsToSave = bundle.hashtagGroups.filter { remote ->
                    if (remote.id in deletedTagIds) return@filter false
                    val local = localTagMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (tagsToSave.isNotEmpty()) {
                    hashtagDao.upsertAll(tagsToSave.map { it.toEntity() })
                    pulled += tagsToSave.size
                }

                val localNoteMap = localNotes.associateBy { it.id }
                val notesToSave = bundle.notes.filter { remote ->
                    if (remote.id in deletedNoteIds) return@filter false
                    val local = localNoteMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (notesToSave.isNotEmpty()) {
                    noteDao.upsertAll(notesToSave.map { it.toEntity() })
                    pulled += notesToSave.size
                }

                val localLinkMap = localLinks.associateBy { it.id }
                val linksToSave = bundle.links.filter { remote ->
                    if (remote.id in deletedLinkIds) return@filter false
                    val local = localLinkMap[remote.id]
                    local == null || remote.updatedAtMillis > local.updatedAtMillis
                }
                if (linksToSave.isNotEmpty()) {
                    linkDao.upsertAll(linksToSave.map { it.toEntity() })
                    pulled += linksToSave.size
                }
            }

            if (firstPushError == null) {
                hasPendingNonScriptSync = false
            }

            SyncReport(
                pushedCount = pushed,
                pulledCount = pulled,
                timestampMillis = PlatformTime.currentTimeMillis()
            )
        }
    }

    private suspend fun recordPendingDelete(entityType: String, id: String) {
        val store = settingsStore ?: return
        val item = PendingCloudDelete(entityType = entityType, id = id)
        store.updateSettings { current ->
            if (current.pendingCloudDeletes.any { it == item }) current
            else current.copy(pendingCloudDeletes = current.pendingCloudDeletes + item)
        }
    }

    private suspend fun clearPendingDelete(entityType: String, id: String) {
        val store = settingsStore ?: return
        store.updateSettings { current ->
            val filtered = current.pendingCloudDeletes.filterNot {
                it.entityType == entityType && it.id == id
            }
            if (filtered.size == current.pendingCloudDeletes.size) current
            else current.copy(pendingCloudDeletes = filtered)
        }
    }

    private suspend fun flushPendingDeletes(): List<PendingCloudDelete> {
        val store = settingsStore ?: return emptyList()
        val pending = store.settings.first().pendingCloudDeletes
        if (pending.isEmpty()) return emptyList()

        val succeeded = mutableSetOf<PendingCloudDelete>()
        for (item in pending) {
            val deleted = when (item.entityType) {
                ENTITY_SCRIPTS -> cloudSyncService.deleteScript(item.id)
                ENTITY_CAPTIONS -> cloudSyncService.deleteCaption(item.id)
                ENTITY_HASHTAGS -> cloudSyncService.deleteHashtagGroup(item.id)
                ENTITY_NOTES -> cloudSyncService.deleteNote(item.id)
                ENTITY_LINKS -> cloudSyncService.deleteLink(item.id)
                else -> true
            }
            if (deleted) {
                succeeded += item
            }
        }
        if (succeeded.isNotEmpty()) {
            store.updateSettings { current ->
                current.copy(
                    pendingCloudDeletes = current.pendingCloudDeletes.filterNot { it in succeeded }
                )
            }
        }
        return store.settings.first().pendingCloudDeletes
    }

    private companion object {
        const val ENTITY_SCRIPTS = "scripts"
        const val ENTITY_CAPTIONS = "captions"
        const val ENTITY_HASHTAGS = "hashtag_groups"
        const val ENTITY_NOTES = "notes"
        const val ENTITY_LINKS = "links"
    }

    private fun syncReminder(script: Script) {
        val pubDate = script.publishingDateMillis
        val now = PlatformTime.currentTimeMillis()
        if (script.reminderEnabled && pubDate != null && !script.isSentOrUsed && pubDate > now) {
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
