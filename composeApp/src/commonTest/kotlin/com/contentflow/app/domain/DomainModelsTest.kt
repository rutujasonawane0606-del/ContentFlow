package com.contentflow.app.domain

import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.LinkCategory
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.domain.model.isValidWebUrl
import com.contentflow.app.domain.model.normalizeWebUrl
import com.contentflow.app.domain.model.teleprompterBodyText
import com.contentflow.app.domain.model.teleprompterEstimatedSeconds
import com.contentflow.app.domain.model.teleprompterWordCount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DomainModelsTest {

    private fun sampleScript(
        body: String = "",
        description: String = "",
        status: ScriptStatus = ScriptStatus.DRAFT,
        sentAtMillis: Long? = null
    ) = Script(
        id = "scr_1",
        title = "Reel Hook",
        description = description,
        body = body,
        status = status,
        platform = PlatformType.INSTAGRAM,
        category = ScriptCategory.TECH,
        editorName = "Creator",
        publishingDateMillis = null,
        reminderEnabled = false,
        isFavorite = false,
        instagramCaption = "",
        youtubeDescription = "",
        hashtags = "",
        links = "",
        voiceOverNotes = "",
        thumbnailIdea = "",
        createdAtMillis = 1_000L,
        updatedAtMillis = 2_000L,
        sentAtMillis = sentAtMillis
    )

    @Test
    fun scriptWordCountAndReadingEstimate() {
        val empty = sampleScript(body = "   ")
        assertEquals(0, empty.wordCount)
        assertEquals(0, empty.estimatedMinutes)
        assertEquals(0, empty.estimatedSeconds)
        assertEquals("0 sec read", empty.estimatedReadLabel)

        val tenWords = sampleScript(body = "one two three four five six seven eight nine ten")
        assertEquals(10, tenWords.wordCount)
        assertEquals(1, tenWords.estimatedMinutes)
        assertEquals(5, tenWords.estimatedSeconds)
        assertEquals("~5 sec read", tenWords.estimatedReadLabel)

        val fallbackTeleprompter = sampleScript(body = "", description = "Hello creators welcome back")
        assertEquals("Hello creators welcome back", fallbackTeleprompter.teleprompterBodyText)
        assertEquals(4, fallbackTeleprompter.teleprompterWordCount)
        assertTrue(fallbackTeleprompter.teleprompterEstimatedSeconds > 0)
    }

    @Test
    fun scriptSentOrUsedState() {
        assertFalse(sampleScript(status = ScriptStatus.READY_TO_RECORD, sentAtMillis = null).isSentOrUsed)
        assertTrue(sampleScript(status = ScriptStatus.DRAFT, sentAtMillis = 5_000L).isSentOrUsed)
        assertTrue(sampleScript(status = ScriptStatus.PUBLISHED, sentAtMillis = null).isSentOrUsed)
    }

    @Test
    fun webUrlValidationAndNormalization() {
        assertTrue(isValidWebUrl("https://youtube.com/@creator"))
        assertTrue(isValidWebUrl("instagram.com/reel/123"))
        assertFalse(isValidWebUrl(""))
        assertFalse(isValidWebUrl("not a valid link"))
        assertFalse(isValidWebUrl("hello"))

        assertEquals("https://youtube.com", normalizeWebUrl("youtube.com"))
        assertEquals("https://contentflow.app", normalizeWebUrl("https://contentflow.app"))
        assertEquals("", normalizeWebUrl("   "))
    }

    @Test
    fun customPlatformAndCategoryParsing() {
        assertEquals(PlatformType.INSTAGRAM, PlatformType.fromName("instagram"))
        assertEquals(PlatformType.YOUTUBE, PlatformType.fromName("YouTube"))
        val customPlatform = PlatformType.custom("Snapchat")
        assertEquals("Snapchat", customPlatform.label)

        assertEquals(ScriptCategory.TECH, ScriptCategory.fromName("tech"))
        val customCat = ScriptCategory.custom("Fitness")
        assertEquals("Fitness", customCat.label)
        assertEquals(ScriptStatus.SCHEDULED, ScriptStatus.fromName("SCHEDULED"))
    }

    @Test
    fun authUserInitialsAndLinkFormatting() {
        assertEquals("RS", AuthUser("1", "r@example.com", "Rutuja Sonawane").initials)
        assertEquals("RU", AuthUser("2", "rutuja@example.com", "").initials)
        assertEquals("CF", AuthUser("3", "", "").initials)

        val link = CreatorLink(
            id = "lnk_1",
            title = "Mic",
            url = "https://example.com/mic",
            note = "Wireless",
            category = LinkCategory.PRODUCT,
            updatedAtMillis = 1L
        )
        assertEquals("Mic: https://example.com/mic (Wireless)", link.formatForCopy())
    }
}
