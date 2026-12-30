package com.contentflow.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scripts")
data class ScriptEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val body: String,
    val status: String,
    val platform: String,
    val category: String,
    val editorName: String,
    val publishingDateMillis: Long?,
    val reminderEnabled: Boolean,
    val isFavorite: Boolean,
    val isPinned: Boolean = false,
    val instagramCaption: String,
    val youtubeDescription: String,
    val hashtags: String,
    val links: String = "",
    val voiceOverNotes: String,
    val thumbnailIdea: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val syncedAtMillis: Long?,
    val sentAtMillis: Long? = null,
    val reminderSentAtMillis: Long? = null,
    val recordedVideoUri: String = ""
)

@Entity(tableName = "caption_templates")
data class CaptionTemplateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val platform: String,
    val content: String,
    val isFavorite: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "hashtag_groups")
data class HashtagGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val hashtags: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "creator_notes")
data class CreatorNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val type: String,
    val platform: String,
    val isPinned: Boolean,
    val linkedScriptId: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "creator_links")
data class CreatorLinkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val note: String,
    val category: String,
    val isFavorite: Boolean,
    val updatedAtMillis: Long
)
