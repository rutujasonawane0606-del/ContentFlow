package com.contentflow.app.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.ceil

@Serializable
enum class VideoQualityOption(val label: String) {
    HD("720p HD"),
    FHD("1080p Full HD")
}

@Serializable
enum class PrompterTextColor(val label: String, val hexArgb: Long) {
    WHITE("White", 0xFFFFFFFF),
    YELLOW("Yellow", 0xFFFACC15),
    SKY_BLUE("Sky Blue", 0xFF38BDF8),
    NEON_MINT("Neon Green", 0xFF4ADE80)
}

@Serializable
data class PendingCloudDelete(
    val entityType: String,
    val id: String
)

@Serializable
data class PrompterSettings(
    /** Auto-scroll speed in dp per second. */
    val scrollSpeedDpPerSec: Float = 42f,
    /** Font size in sp. */
    val fontSizeSp: Float = 24f,
    /** Background scrim opacity behind the script (0.0f..0.88f). */
    val backgroundOpacity: Float = 0.52f,
    /** Height of the teleprompter overlay as a fraction of screen height (0.28f..0.58f). */
    val overlayHeightFraction: Float = 0.44f,
    /** Flip script horizontally for glass teleprompter rigs. */
    val mirrorMode: Boolean = false,
    /** Show eye-level focus band near the front camera lens. */
    val showReadingGuide: Boolean = true,
    /** Countdown seconds before recording starts (0 = off, 3, or 5). */
    val countdownSeconds: Int = 3,
    /** Automatically start scrolling when recording starts. */
    val autoScrollOnRecord: Boolean = true,
    /** Preferred video quality. */
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD,
    /** Record microphone audio alongside video. */
    val audioEnabled: Boolean = true,
    /** Reading text color inside the teleprompter overlay. */
    val textColor: PrompterTextColor = PrompterTextColor.WHITE,
    /** Recorder screen brightness override (-1f = system auto, 0.1f..1.0f = manual). */
    val screenBrightness: Float = -1f,
    /** Dark Neon Creator Studio theme (true = Dark Mode, false = Vibrant Aurora Light). */
    val darkModeEnabled: Boolean = true,
    /** Whether the first-launch feature showcase on Splash has already been completed. */
    val hasSeenOnboarding: Boolean = false,
    /** Pending cloud deletions queued while offline/signed out so deleted items stay deleted on next sync. */
    val pendingCloudDeletes: List<PendingCloudDelete> = emptyList(),
    /** Last Firebase UID synced on this device so switching accounts never leaks local data across users. */
    val lastSyncedUserUid: String = ""
)

val Script.teleprompterBodyText: String
    get() = body.trim()
        .ifBlank { description.trim() }
        .ifBlank { instagramCaption.trim() }
        .ifBlank { youtubeDescription.trim() }
        .ifBlank { voiceOverNotes.trim() }

val Script.teleprompterWordCount: Int
    get() = teleprompterBodyText
        .split(Regex("\\s+"))
        .count { it.isNotBlank() }

val Script.teleprompterEstimatedSeconds: Int
    get() = if (teleprompterWordCount == 0) 0 else ceil(teleprompterWordCount / 130.0 * 60.0).toInt()

fun formatPrompterDuration(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val mins = (safeSeconds / 60).toString().padStart(2, '0')
    val secs = (safeSeconds % 60).toString().padStart(2, '0')
    return "$mins:$secs"
}
