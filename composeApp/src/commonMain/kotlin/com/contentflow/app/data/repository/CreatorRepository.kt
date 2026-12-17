package com.contentflow.app.data.repository

import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.DashboardSummary
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.SyncReport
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

    fun isCloudSyncConfigured(): Boolean
    suspend fun syncAllWithCloud(): Result<SyncReport>
}
