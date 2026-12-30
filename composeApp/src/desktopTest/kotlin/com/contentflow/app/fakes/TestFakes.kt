package com.contentflow.app.fakes

import com.contentflow.app.data.local.dao.CaptionDao
import com.contentflow.app.data.local.dao.HashtagDao
import com.contentflow.app.data.local.dao.LinkDao
import com.contentflow.app.data.local.dao.NoteDao
import com.contentflow.app.data.local.dao.ScriptDao
import com.contentflow.app.data.local.entity.CaptionTemplateEntity
import com.contentflow.app.data.local.entity.CreatorLinkEntity
import com.contentflow.app.data.local.entity.CreatorNoteEntity
import com.contentflow.app.data.local.entity.HashtagGroupEntity
import com.contentflow.app.data.local.entity.ScriptEntity
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CloudSyncBundle
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.Script
import com.contentflow.app.platform.CloudSyncService
import com.contentflow.app.platform.CloudSyncStatus
import com.contentflow.app.platform.PrompterSettingsStore
import com.contentflow.app.platform.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class FakeScriptDao : ScriptDao {
    private val store = MutableStateFlow<Map<String, ScriptEntity>>(emptyMap())

    override fun observeAll(): Flow<List<ScriptEntity>> =
        store.map {
            it.values.sortedWith(
                compareByDescending<ScriptEntity> { item -> item.isPinned }
                    .thenByDescending { item -> item.updatedAtMillis }
            )
        }

    override suspend fun getAllOnce(): List<ScriptEntity> = store.value.values.toList()

    override fun observeById(id: String): Flow<ScriptEntity?> = store.map { it[id] }

    override suspend fun getById(id: String): ScriptEntity? = store.value[id]

    override suspend fun count(): Int = store.value.size

    override suspend fun upsert(entity: ScriptEntity) {
        store.value = store.value + (entity.id to entity)
    }

    override suspend fun upsertAll(entities: List<ScriptEntity>) {
        val mutable = store.value.toMutableMap()
        entities.forEach { mutable[it.id] = it }
        store.value = mutable
    }

    override suspend fun deleteById(id: String) {
        store.value = store.value - id
    }

    override suspend fun deleteAll() {
        store.value = emptyMap()
    }

    override suspend fun deleteSeedRecords() {
        store.value = store.value.filterKeys { !it.startsWith("seed_") }
    }
}

class FakeCaptionDao : CaptionDao {
    private val store = MutableStateFlow<Map<String, CaptionTemplateEntity>>(emptyMap())
    override fun observeAll(): Flow<List<CaptionTemplateEntity>> =
        store.map { it.values.sortedByDescending { item -> item.updatedAtMillis } }
    override suspend fun getAllOnce(): List<CaptionTemplateEntity> = store.value.values.toList()
    override suspend fun count(): Int = store.value.size
    override suspend fun upsert(entity: CaptionTemplateEntity) { store.value = store.value + (entity.id to entity) }
    override suspend fun upsertAll(entities: List<CaptionTemplateEntity>) {
        val mutable = store.value.toMutableMap()
        entities.forEach { mutable[it.id] = it }
        store.value = mutable
    }
    override suspend fun deleteById(id: String) { store.value = store.value - id }
    override suspend fun deleteAll() { store.value = emptyMap() }
    override suspend fun deleteSeedRecords() { store.value = store.value.filterKeys { !it.startsWith("seed_") } }
}

class FakeHashtagDao : HashtagDao {
    private val store = MutableStateFlow<Map<String, HashtagGroupEntity>>(emptyMap())
    override fun observeAll(): Flow<List<HashtagGroupEntity>> =
        store.map { it.values.sortedByDescending { item -> item.updatedAtMillis } }
    override suspend fun getAllOnce(): List<HashtagGroupEntity> = store.value.values.toList()
    override suspend fun count(): Int = store.value.size
    override suspend fun upsert(entity: HashtagGroupEntity) { store.value = store.value + (entity.id to entity) }
    override suspend fun upsertAll(entities: List<HashtagGroupEntity>) {
        val mutable = store.value.toMutableMap()
        entities.forEach { mutable[it.id] = it }
        store.value = mutable
    }
    override suspend fun deleteById(id: String) { store.value = store.value - id }
    override suspend fun deleteAll() { store.value = emptyMap() }
    override suspend fun deleteSeedRecords() { store.value = store.value.filterKeys { !it.startsWith("seed_") } }
}

class FakeNoteDao : NoteDao {
    private val store = MutableStateFlow<Map<String, CreatorNoteEntity>>(emptyMap())
    override fun observeAll(): Flow<List<CreatorNoteEntity>> =
        store.map { it.values.sortedByDescending { item -> item.updatedAtMillis } }
    override suspend fun getAllOnce(): List<CreatorNoteEntity> = store.value.values.toList()
    override suspend fun count(): Int = store.value.size
    override suspend fun upsert(entity: CreatorNoteEntity) { store.value = store.value + (entity.id to entity) }
    override suspend fun upsertAll(entities: List<CreatorNoteEntity>) {
        val mutable = store.value.toMutableMap()
        entities.forEach { mutable[it.id] = it }
        store.value = mutable
    }
    override suspend fun deleteById(id: String) { store.value = store.value - id }
    override suspend fun deleteAll() { store.value = emptyMap() }
    override suspend fun deleteSeedRecords() { store.value = store.value.filterKeys { !it.startsWith("seed_") } }
}

class FakeLinkDao : LinkDao {
    private val store = MutableStateFlow<Map<String, CreatorLinkEntity>>(emptyMap())
    override fun observeAll(): Flow<List<CreatorLinkEntity>> =
        store.map { it.values.sortedByDescending { item -> item.updatedAtMillis } }
    override suspend fun getAllOnce(): List<CreatorLinkEntity> = store.value.values.toList()
    override suspend fun upsert(entity: CreatorLinkEntity) { store.value = store.value + (entity.id to entity) }
    override suspend fun upsertAll(entities: List<CreatorLinkEntity>) {
        val mutable = store.value.toMutableMap()
        entities.forEach { mutable[it.id] = it }
        store.value = mutable
    }
    override suspend fun deleteById(id: String) { store.value = store.value - id }
    override suspend fun deleteAll() { store.value = emptyMap() }
}

class FakeReminderScheduler : ReminderScheduler {
    val scheduled = mutableMapOf<String, Long>()
    val cancelled = mutableListOf<String>()

    override fun scheduleReminder(scriptId: String, title: String, platformLabel: String, triggerAtMillis: Long) {
        scheduled[scriptId] = triggerAtMillis
    }

    override fun cancelReminder(scriptId: String) {
        scheduled.remove(scriptId)
        cancelled += scriptId
    }
}

class FakePrompterSettingsStore : PrompterSettingsStore {
    private val state = MutableStateFlow(PrompterSettings())
    override val settings: Flow<PrompterSettings> = state

    override suspend fun updateSettings(transform: (PrompterSettings) -> PrompterSettings) {
        state.value = transform(state.value)
    }

    fun current(): PrompterSettings = state.value
}

class FakeCloudSyncService(
    var cloudConfigured: Boolean = true
) : CloudSyncService {
    private val _syncStatus = MutableStateFlow(CloudSyncStatus())
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    val cloudScripts = linkedMapOf<String, Script>()
    val cloudCaptions = linkedMapOf<String, CaptionTemplate>()
    val cloudHashtags = linkedMapOf<String, HashtagGroup>()
    val cloudNotes = linkedMapOf<String, CreatorNote>()
    val cloudLinks = linkedMapOf<String, CreatorLink>()

    var failNextScriptSyncCount: Int = 0
    var failDeletes: Boolean = false
    var errorMessage: String? = null
    var scriptSyncAttempts: Int = 0

    override fun isCloudConfigured(): Boolean = cloudConfigured
    override fun lastSyncError(): String? = errorMessage

    override suspend fun syncScript(script: Script): Boolean {
        scriptSyncAttempts++
        if (!cloudConfigured) {
            errorMessage = "Not signed in"
            _syncStatus.value = _syncStatus.value.copy(lastError = errorMessage)
            return false
        }
        if (failNextScriptSyncCount > 0) {
            failNextScriptSyncCount--
            errorMessage = "Temporary network failure"
            _syncStatus.value = _syncStatus.value.copy(lastError = errorMessage)
            return false
        }
        cloudScripts[script.id] = script
        errorMessage = null
        _syncStatus.value = CloudSyncStatus(isSyncing = false, lastError = null, lastSyncedAtMillis = 999L)
        return true
    }

    override suspend fun deleteScript(scriptId: String): Boolean {
        if (!cloudConfigured || failDeletes) return false
        cloudScripts.remove(scriptId)
        return true
    }

    override suspend fun syncCaption(caption: CaptionTemplate): Boolean {
        if (!cloudConfigured) return false
        cloudCaptions[caption.id] = caption
        return true
    }

    override suspend fun deleteCaption(captionId: String): Boolean {
        if (!cloudConfigured || failDeletes) return false
        cloudCaptions.remove(captionId)
        return true
    }

    override suspend fun syncHashtagGroup(group: HashtagGroup): Boolean {
        if (!cloudConfigured) return false
        cloudHashtags[group.id] = group
        return true
    }

    override suspend fun deleteHashtagGroup(groupId: String): Boolean {
        if (!cloudConfigured || failDeletes) return false
        cloudHashtags.remove(groupId)
        return true
    }

    override suspend fun syncNote(note: CreatorNote): Boolean {
        if (!cloudConfigured) return false
        cloudNotes[note.id] = note
        return true
    }

    override suspend fun deleteNote(noteId: String): Boolean {
        if (!cloudConfigured || failDeletes) return false
        cloudNotes.remove(noteId)
        return true
    }

    override suspend fun syncLink(link: CreatorLink): Boolean {
        if (!cloudConfigured) return false
        cloudLinks[link.id] = link
        return true
    }

    override suspend fun deleteLink(linkId: String): Boolean {
        if (!cloudConfigured || failDeletes) return false
        cloudLinks.remove(linkId)
        return true
    }

    override suspend fun fetchAllFromCloud(): CloudSyncBundle? {
        if (!cloudConfigured) return null
        return CloudSyncBundle(
            scripts = cloudScripts.values.toList(),
            captions = cloudCaptions.values.toList(),
            hashtagGroups = cloudHashtags.values.toList(),
            notes = cloudNotes.values.toList(),
            links = cloudLinks.values.toList()
        )
    }

    override suspend fun deleteAllUserData(): Boolean {
        if (!cloudConfigured) return false
        cloudScripts.clear()
        cloudCaptions.clear()
        cloudHashtags.clear()
        cloudNotes.clear()
        cloudLinks.clear()
        return true
    }
}
