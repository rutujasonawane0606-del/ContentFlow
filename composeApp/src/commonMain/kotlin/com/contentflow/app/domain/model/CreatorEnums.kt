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

data class PlatformType(
    val name: String,
    val label: String,
    val shortLabel: String
) {
    companion object {
        val INSTAGRAM = PlatformType("INSTAGRAM", "Instagram", "Instagram")
        val YOUTUBE = PlatformType("YOUTUBE", "YouTube", "YouTube")
        val LINKEDIN = PlatformType("LINKEDIN", "LinkedIn", "LinkedIn")
        val FACEBOOK = PlatformType("FACEBOOK", "Facebook", "Facebook")
        val X_TWITTER = PlatformType("X_TWITTER", "X (Twitter)", "X")
        val THREADS = PlatformType("THREADS", "Threads", "Threads")
        val PODCAST = PlatformType("PODCAST", "Podcast", "Podcast")
        val BLOG = PlatformType("BLOG", "Blog", "Blog")
        val BOTH = PlatformType("BOTH", "Multi-Platform", "All Apps")
        val OTHER = PlatformType("OTHER", "Other", "Other")

        val entries: List<PlatformType> = listOf(
            INSTAGRAM,
            YOUTUBE,
            LINKEDIN,
            FACEBOOK,
            X_TWITTER,
            THREADS,
            PODCAST,
            BLOG,
            BOTH
        )

        fun isPreset(platform: PlatformType): Boolean = entries.any { it == platform }

        fun custom(rawName: String): PlatformType {
            val cleaned = rawName.trim()
            if (cleaned.isEmpty()) return OTHER
            if (cleaned.equals("other", ignoreCase = true)) return OTHER
            entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true) ||
                    it.shortLabel.equals(cleaned, ignoreCase = true)
            }?.let { return it }

            return PlatformType(
                name = cleaned,
                label = cleaned,
                shortLabel = cleaned
            )
        }

        fun fromName(value: String): PlatformType {
            val cleaned = value.trim()
            if (cleaned.isEmpty()) return INSTAGRAM
            if (cleaned.equals("other", ignoreCase = true)) return OTHER
            entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            }?.let { return it }
            return custom(cleaned)
        }
    }
}

data class ScriptCategory(
    val name: String,
    val label: String
) {
    companion object {
        val TECH = ScriptCategory("TECH", "Tech")
        val EDUCATION = ScriptCategory("EDUCATION", "Education")
        val ENTERTAINMENT = ScriptCategory("ENTERTAINMENT", "Entertainment")
        val VLOG = ScriptCategory("VLOG", "Vlog")
        val REVIEW = ScriptCategory("REVIEW", "Review")
        val TUTORIAL = ScriptCategory("TUTORIAL", "Tutorial")
        val MOTIVATION = ScriptCategory("MOTIVATION", "Motivation")
        val TRENDING = ScriptCategory("TRENDING", "Trending")
        val OTHER = ScriptCategory("OTHER", "Other")

        val entries: List<ScriptCategory> = listOf(
            TECH,
            EDUCATION,
            ENTERTAINMENT,
            VLOG,
            REVIEW,
            TUTORIAL,
            MOTIVATION,
            TRENDING,
            OTHER
        )

        fun isBuiltInNonOther(category: ScriptCategory): Boolean =
            entries.any { it == category && it != OTHER }

        fun custom(rawName: String): ScriptCategory {
            val cleaned = rawName.trim()
            if (cleaned.isEmpty() || cleaned.equals("other", ignoreCase = true)) return OTHER
            entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            }?.let { return it }
            return ScriptCategory(name = cleaned, label = cleaned)
        }

        fun fromName(value: String): ScriptCategory {
            val cleaned = value.trim()
            if (cleaned.isEmpty()) return OTHER
            entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            }?.let { return it }
            return custom(cleaned)
        }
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

data class LinkCategory(
    val name: String,
    val label: String
) {
    companion object {
        val FASHION = LinkCategory("FASHION", "Clothes & Fashion")
        val PRODUCT = LinkCategory("PRODUCT", "Product & Affiliate")
        val SOCIAL = LinkCategory("SOCIAL", "Social Profile")
        val WEBSITE = LinkCategory("WEBSITE", "Website / Blog")
        val COUPON = LinkCategory("COUPON", "Coupon / Promo")
        val OTHER = LinkCategory("OTHER", "Other")

        val entries: List<LinkCategory> = listOf(
            FASHION,
            PRODUCT,
            SOCIAL,
            WEBSITE,
            COUPON,
            OTHER
        )

        fun isPreset(category: LinkCategory): Boolean = entries.any { it == category }

        fun custom(rawName: String): LinkCategory {
            val cleaned = rawName.trim()
            if (cleaned.isEmpty()) return OTHER
            entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            }?.let { return it }

            return LinkCategory(
                name = cleaned,
                label = cleaned
            )
        }

        fun fromName(value: String): LinkCategory {
            val cleaned = value.trim()
            if (cleaned.isEmpty()) return OTHER
            entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            }?.let { return it }
            return custom(cleaned)
        }
    }
}
