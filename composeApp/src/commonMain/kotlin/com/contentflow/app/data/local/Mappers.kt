package com.contentflow.app.data.local

import com.contentflow.app.data.local.entity.CaptionTemplateEntity
import com.contentflow.app.data.local.entity.CreatorLinkEntity
import com.contentflow.app.data.local.entity.CreatorNoteEntity
import com.contentflow.app.data.local.entity.HashtagGroupEntity
import com.contentflow.app.data.local.entity.ScriptEntity
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.LinkCategory
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus

fun ScriptEntity.toDomain(): Script = Script(
    id = id,
    title = title,
    description = description,
    body = body,
    status = ScriptStatus.fromName(status),
    platform = PlatformType.fromName(platform),
    category = ScriptCategory.fromName(category),
    editorName = editorName,
    publishingDateMillis = publishingDateMillis,
    reminderEnabled = reminderEnabled,
    isFavorite = isFavorite,
    isPinned = isPinned,
    instagramCaption = instagramCaption,
    youtubeDescription = youtubeDescription,
    hashtags = hashtags,
    links = links,
    voiceOverNotes = voiceOverNotes,
    thumbnailIdea = thumbnailIdea,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    syncedAtMillis = syncedAtMillis,
    sentAtMillis = sentAtMillis,
    reminderSentAtMillis = reminderSentAtMillis,
    recordedVideoUri = recordedVideoUri
)

fun Script.toEntity(): ScriptEntity = ScriptEntity(
    id = id,
    title = title,
    description = description,
    body = body,
    status = status.name,
    platform = platform.name,
    category = category.name,
    editorName = editorName,
    publishingDateMillis = publishingDateMillis,
    reminderEnabled = reminderEnabled,
    isFavorite = isFavorite,
    isPinned = isPinned,
    instagramCaption = instagramCaption,
    youtubeDescription = youtubeDescription,
    hashtags = hashtags,
    links = links,
    voiceOverNotes = voiceOverNotes,
    thumbnailIdea = thumbnailIdea,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    syncedAtMillis = syncedAtMillis,
    sentAtMillis = sentAtMillis,
    reminderSentAtMillis = reminderSentAtMillis,
    recordedVideoUri = recordedVideoUri
)

fun CaptionTemplateEntity.toDomain(): CaptionTemplate = CaptionTemplate(
    id = id,
    title = title,
    platform = PlatformType.fromName(platform),
    content = content,
    isFavorite = isFavorite,
    updatedAtMillis = updatedAtMillis
)

fun CaptionTemplate.toEntity(): CaptionTemplateEntity = CaptionTemplateEntity(
    id = id,
    title = title,
    platform = platform.name,
    content = content,
    isFavorite = isFavorite,
    updatedAtMillis = updatedAtMillis
)

fun HashtagGroupEntity.toDomain(): HashtagGroup = HashtagGroup(
    id = id,
    name = name,
    category = ScriptCategory.fromName(category),
    hashtags = hashtags,
    updatedAtMillis = updatedAtMillis
)

fun HashtagGroup.toEntity(): HashtagGroupEntity = HashtagGroupEntity(
    id = id,
    name = name,
    category = category.name,
    hashtags = hashtags,
    updatedAtMillis = updatedAtMillis
)

fun CreatorNoteEntity.toDomain(): CreatorNote = CreatorNote(
    id = id,
    title = title,
    content = content,
    type = NoteType.fromName(type),
    platform = PlatformType.fromName(platform),
    isPinned = isPinned,
    linkedScriptId = linkedScriptId,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun CreatorNote.toEntity(): CreatorNoteEntity = CreatorNoteEntity(
    id = id,
    title = title,
    content = content,
    type = type.name,
    platform = platform.name,
    isPinned = isPinned,
    linkedScriptId = linkedScriptId,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun CreatorLinkEntity.toDomain(): CreatorLink = CreatorLink(
    id = id,
    title = title,
    url = url,
    note = note,
    category = LinkCategory.fromName(category),
    isFavorite = isFavorite,
    updatedAtMillis = updatedAtMillis
)

fun CreatorLink.toEntity(): CreatorLinkEntity = CreatorLinkEntity(
    id = id,
    title = title,
    url = url,
    note = note,
    category = category.name,
    isFavorite = isFavorite,
    updatedAtMillis = updatedAtMillis
)
