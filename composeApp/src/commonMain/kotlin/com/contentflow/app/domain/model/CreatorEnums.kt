package com.contentflow.app.domain.model

enum class ScriptStatus(
    val stepNumber: Int,
    val label: String,
    val shortLabel: String
) {
    IDEA(1, "Idea", "Idea"),
    DRAFT(2, "Draft", "Draft"),
    READY_TO_RECORD(3, "Ready to Record", "Ready"),
    RECORDED(4, "Recorded", "Recorded"),
    EDITING(5, "Editing", "Editing"),
    SCHEDULED(6, "Scheduled", "Scheduled"),
    PUBLISHED(7, "Published", "Published");

    companion object {
        fun fromName(value: String): ScriptStatus =
            entries.firstOrNull { it.name == value } ?: IDEA
    }
}

enum class PlatformType(val label: String, val shortLabel: String) {
    INSTAGRAM("Instagram", "IG"),
    YOUTUBE("YouTube", "YT"),
    BOTH("Instagram & YouTube", "IG + YT");

    companion object {
        fun fromName(value: String): PlatformType =
            entries.firstOrNull { it.name == value } ?: INSTAGRAM
    }
}

enum class ScriptCategory(val label: String) {
    TECH("Tech"),
    EDUCATION("Education"),
    ENTERTAINMENT("Entertainment"),
    VLOG("Vlog"),
    REVIEW("Review"),
    TUTORIAL("Tutorial"),
    MOTIVATION("Motivation"),
    TRENDING("Trending"),
    OTHER("Other");

    companion object {
        fun fromName(value: String): ScriptCategory =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}

enum class NoteType(val label: String) {
    CONTENT_IDEA("नवीन Content Idea"),
    TRENDING_TOPIC("Trending Topic"),
    VIDEO_CONCEPT("Video Concept"),
    THUMBNAIL_IDEA("Thumbnail Idea"),
    VOICE_OVER_NOTE("Voice-Over Note");

    companion object {
        fun fromName(value: String): NoteType =
            entries.firstOrNull { it.name == value } ?: CONTENT_IDEA
    }
}
