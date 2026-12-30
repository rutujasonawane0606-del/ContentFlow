package com.contentflow.app.data.repository

import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.DashboardSummary
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.SyncReport
import com.contentflow.app.platform.PlatformTime
import kotlinx.coroutines.flow.Flow

interface CreatorRepository {
    fun observeDashboardSummary(): Flow<DashboardSummary>
    fun observeAllScripts(): Flow<List<Script>>
    fun observeScript(id: String): Flow<Script?>
    suspend fun getScriptById(id: String): Script?
    suspend fun saveScript(script: Script): Script
    suspend fun deleteScript(id: String)
    suspend fun duplicateScript(id: String): Script?
    suspend fun toggleScriptFavorite(id: String)
    suspend fun toggleScriptPin(id: String)
    suspend fun markScriptSent(id: String, sentAtMillis: Long = PlatformTime.currentTimeMillis())
    suspend fun unmarkScriptSent(id: String)
    suspend fun markReminderDelivered(id: String, deliveredAtMillis: Long = PlatformTime.currentTimeMillis())
    suspend fun reschedulePendingReminders()

    fun observeCaptions(): Flow<List<CaptionTemplate>>
    suspend fun saveCaption(caption: CaptionTemplate)
    suspend fun deleteCaption(id: String)
    suspend fun toggleCaptionFavorite(caption: CaptionTemplate)

    fun observeHashtagGroups(): Flow<List<HashtagGroup>>
    suspend fun saveHashtagGroup(group: HashtagGroup)
    suspend fun deleteHashtagGroup(id: String)

    fun observeNotes(): Flow<List<CreatorNote>>
    suspend fun saveNote(note: CreatorNote)
    suspend fun deleteNote(id: String)
    suspend fun toggleNotePin(note: CreatorNote)
    suspend fun convertNoteToScript(note: CreatorNote): Script

    fun observeLinks(): Flow<List<CreatorLink>>
    suspend fun saveLink(link: CreatorLink)
    suspend fun deleteLink(id: String)
    suspend fun toggleLinkFavorite(link: CreatorLink)

    fun observePendingSyncCount(): Flow<Int>
    fun isCloudSyncConfigured(): Boolean
    suspend fun syncAllWithCloud(): Result<SyncReport>
    suspend fun syncPendingScriptsIfNeeded(): Result<SyncReport>?
    suspend fun prepareForAccountSession(uid: String)
    suspend fun clearSyncQueueOnSignOut()
    suspend fun clearLocalUserData()
}
