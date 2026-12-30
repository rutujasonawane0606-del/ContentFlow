package com.contentflow.app.domain.model

data class Script(
    val id: String,
    val title: String,
    val description: String,
    val body: String,
    val status: ScriptStatus,
    val platform: PlatformType,
    val category: ScriptCategory,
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
    val syncedAtMillis: Long? = null,
    val sentAtMillis: Long? = null,
    val reminderSentAtMillis: Long? = null,
    val recordedVideoUri: String = ""
) {
    val isSentOrUsed: Boolean
        get() = sentAtMillis != null || status == ScriptStatus.PUBLISHED

    val wordCount: Int
        get() = body.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    val estimatedMinutes: Int
        get() = if (wordCount == 0) 0 else ((wordCount + 129) / 130)

    val estimatedSeconds: Int
        get() = if (wordCount == 0) 0 else ((wordCount * 60 + 129) / 130).coerceAtLeast(1)

    val estimatedReadLabel: String
        get() = when {
            estimatedSeconds == 0 -> "0 sec read"
            estimatedSeconds < 60 -> "~$estimatedSeconds sec read"
            else -> {
                val mins = estimatedSeconds / 60
                val secs = estimatedSeconds % 60
                if (secs == 0) "~$mins min read" else "~${mins}m ${secs}s read"
            }
        }
}

data class CaptionTemplate(
    val id: String,
    val title: String,
    val platform: PlatformType,
    val content: String,
    val isFavorite: Boolean,
    val updatedAtMillis: Long
)

data class HashtagGroup(
    val id: String,
    val name: String,
    val category: ScriptCategory,
    val hashtags: String,
    val updatedAtMillis: Long
)

data class CreatorNote(
    val id: String,
    val title: String,
    val content: String,
    val type: NoteType,
    val platform: PlatformType,
    val isPinned: Boolean,
    val linkedScriptId: String? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class CreatorLink(
    val id: String,
    val title: String,
    val url: String,
    val note: String = "",
    val category: LinkCategory = LinkCategory.FASHION,
    val isFavorite: Boolean = false,
    val updatedAtMillis: Long
) {
    fun formatForCopy(): String = buildString {
        append(title.trim())
        append(": ")
        append(url.trim())
        if (note.isNotBlank()) {
            append(" (${note.trim()})")
        }
    }
}

data class DashboardSummary(
    val totalScripts: Int = 0,
    val draftScripts: Int = 0,
    val readyToRecordScripts: Int = 0,
    val publishedScripts: Int = 0,
    val scheduledScriptsCount: Int = 0,
    val sentUsedScripts: Int = 0,
    val upcomingContentCount: Int = 0,
    val missedContentCount: Int = 0,
    val statusCounts: Map<ScriptStatus, Int> = emptyMap(),
    val recentScripts: List<Script> = emptyList(),
    val upcomingScripts: List<Script> = emptyList(),
    val overdueCheckInScript: Script? = null
)

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String
) {
    val initials: String
        get() {
            val source = displayName.ifBlank { email }.trim()
            if (source.isEmpty()) return "CF"
            val parts = source.split(Regex("\\s+")).filter { it.isNotBlank() }
            return if (parts.size >= 2) {
                "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            } else {
                source.take(2).uppercase()
            }
        }
}

sealed interface AuthResult {
    data class Success(val user: AuthUser) : AuthResult
    data class Error(val message: String) : AuthResult
}

data class CloudSyncBundle(
    val scripts: List<Script>,
    val captions: List<CaptionTemplate>,
    val hashtagGroups: List<HashtagGroup>,
    val notes: List<CreatorNote>,
    val links: List<CreatorLink> = emptyList()
)

data class SyncReport(
    val pushedCount: Int,
    val pulledCount: Int,
    val timestampMillis: Long
)

private val WEB_URL_REGEX = Regex(
    pattern = "^(?:https?://)?(?:www\\.)?[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)+(?::\\d{1,5})?(?:/[^\\s]*)?$",
    option = RegexOption.IGNORE_CASE
)

fun isValidWebUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed.contains(Regex("\\s"))) return false
    return WEB_URL_REGEX.matches(trimmed)
}

fun normalizeWebUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
}
