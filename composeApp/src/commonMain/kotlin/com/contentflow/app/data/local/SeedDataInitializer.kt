package com.contentflow.app.data.local

import com.contentflow.app.data.local.dao.CaptionDao
import com.contentflow.app.data.local.dao.HashtagDao
import com.contentflow.app.data.local.dao.NoteDao
import com.contentflow.app.data.local.dao.ScriptDao
import com.contentflow.app.data.local.entity.CaptionTemplateEntity
import com.contentflow.app.data.local.entity.CreatorNoteEntity
import com.contentflow.app.data.local.entity.HashtagGroupEntity
import com.contentflow.app.data.local.entity.ScriptEntity
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.PlatformTime
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SeedDataInitializer(
    private val scriptDao: ScriptDao,
    private val captionDao: CaptionDao,
    private val hashtagDao: HashtagDao,
    private val noteDao: NoteDao
) {
    private val mutex = Mutex()
    private var seeded = false

    suspend fun ensureSeeded() {
        if (seeded) return
        mutex.withLock {
            if (seeded) return
            val now = PlatformTime.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L

            val isFreshInstall = scriptDao.count() == 0 &&
                captionDao.count() == 0 &&
                hashtagDao.count() == 0 &&
                noteDao.count() == 0

            if (isFreshInstall) {
                scriptDao.upsertAll(
                    listOf(
                        ScriptEntity(
                            id = "seed_script_1",
                            title = "5 AI Tools जे तुमचा Daily Editing Time अर्धा करतील",
                            description = "Fast-paced 60s Instagram Reel with screen recordings & hook",
                            body = """
                                [HOOK - 0:00 to 0:04]
                                अजूनही तुम्ही तासन्‌तास video editing करताय का? हे ५ AI tools तुमचा वेळ ५०% वाचवतील!
                                
                                [POINT 1 - Auto Captions]
                                1. मराठी आणि English captions एका क्लिकवर generate करा.
                                
                                [POINT 2 - Audio Cleanup]
                                2. Background noise फक्त एका toggle ने साफ करा.
                                
                                [CTA]
                                अशाच creator tips साठी आत्ताच Save आणि Follow करा!
                            """.trimIndent(),
                            status = ScriptStatus.READY_TO_RECORD.name,
                            platform = PlatformType.INSTAGRAM.name,
                            category = ScriptCategory.TECH.name,
                            editorName = "Rohan Patil",
                            publishingDateMillis = now + 2 * dayMs,
                            reminderEnabled = true,
                            isFavorite = true,
                            instagramCaption = "वेळ वाचवणारे ५ भन्नाट AI Tools! कोणतं tool आवडलं comment मध्ये सांगा.",
                            youtubeDescription = "",
                            hashtags = "#CreatorTips #AITools #MarathiTech #ReelsIndia #VideoEditing",
                            voiceOverNotes = "Energetic pace, emphasize '50% time save' in hook",
                            thumbnailIdea = "Split screen: Tired editor vs Chill creator with 5 AI icons",
                            createdAtMillis = now - 3 * dayMs,
                            updatedAtMillis = now - 3600_000L,
                            syncedAtMillis = null
                        ),
                        ScriptEntity(
                            id = "seed_script_2",
                            title = "Beginner Creators साठी Complete Camera & Mic Setup 2026",
                            description = "8-minute YouTube tutorial covering budget lighting and audio",
                            body = """
                                [INTRO]
                                नमस्कार मित्रांनो! नवीन YouTube channel सुरू करायचंय पण महागडा कॅमेरा नाही? काळजी करू नका.
                                
                                [CHAPTER 1: Smartphone Settings]
                                4K 30fps किंवा 1080p 60fps कसं वापरावं ते पाहूया.
                                
                                [CHAPTER 2: Audio Matters Most]
                                Video पेक्षा audio clean असणं का महत्वाचं आहे.
                                
                                [OUTRO]
                                Links खाली description मध्ये दिल्या आहेत. Subscribe करायला विसरू नका!
                            """.trimIndent(),
                            status = ScriptStatus.EDITING.name,
                            platform = PlatformType.YOUTUBE.name,
                            category = ScriptCategory.TUTORIAL.name,
                            editorName = "Sneha Kulkarni",
                            publishingDateMillis = now + 4 * dayMs,
                            reminderEnabled = true,
                            isFavorite = true,
                            instagramCaption = "",
                            youtubeDescription = "कमी बजेटमध्ये प्रोफेशनल YouTube Setup कसा करावा याची संपूर्ण माहिती!\n\nChapters:\n00:00 Intro\n01:20 Smartphone Settings\n04:05 Mic & Audio",
                            hashtags = "#YouTubeTips #CreatorSetup #MarathiCreator #Filmmaking",
                            voiceOverNotes = "Calm & clear studio tone, add B-roll for mic comparison",
                            thumbnailIdea = "Clean desk setup + bold yellow text 'BUDGET PRO SETUP'",
                            createdAtMillis = now - 5 * dayMs,
                            updatedAtMillis = now - 7200_000L,
                            syncedAtMillis = null
                        ),
                        ScriptEntity(
                            id = "seed_script_3",
                            title = "Consistency कशी ठेवायची जेव्हा Views येत नाहीत?",
                            description = "Motivational short-form story for creators",
                            body = """
                                [HOOK]
                                पहिल्या १० reels वर फक्त २०० views आले म्हणून थांबू नका...
                                
                                [STORY]
                                प्रत्येक मोठ्या creator ने शून्यापासून सुरुवात केली होती. 1% दररोज सुधारणा करा.
                            """.trimIndent(),
                            status = ScriptStatus.DRAFT.name,
                            platform = PlatformType.BOTH.name,
                            category = ScriptCategory.MOTIVATION.name,
                            editorName = "",
                            publishingDateMillis = now - dayMs,
                            reminderEnabled = false,
                            isFavorite = false,
                            instagramCaption = "पहिल्या १०० videos ही तुमची practice असते. थांबू नका!",
                            youtubeDescription = "Consistency tips for small content creators.",
                            hashtags = "#ContentCreator #Motivation #NeverGiveUp #MarathiReel",
                            voiceOverNotes = "Slow emotional background music",
                            thumbnailIdea = "Graph going flat then suddenly shooting up",
                            createdAtMillis = now - 6 * dayMs,
                            updatedAtMillis = now - 86_400_000L,
                            syncedAtMillis = null
                        ),
                        ScriptEntity(
                            id = "seed_script_4",
                            title = "Unboxing New Wireless Mic — Honest 7-Day Review",
                            description = "Published YouTube & Reels review",
                            body = """
                                [HOOK]
                                ७ दिवस वापरल्यानंतर या wireless mic चं खरं सत्य!
                                
                                [TEST]
                                Outdoor traffic noise test + Indoor echo test.
                            """.trimIndent(),
                            status = ScriptStatus.PUBLISHED.name,
                            platform = PlatformType.BOTH.name,
                            category = ScriptCategory.REVIEW.name,
                            editorName = "Rohan Patil",
                            publishingDateMillis = now - 4 * dayMs,
                            reminderEnabled = false,
                            isFavorite = false,
                            instagramCaption = "७ दिवसांचा प्रामाणिक review! तुमचा mic कोणता आहे?",
                            youtubeDescription = "Honest 7-day wireless mic review with outdoor audio test.",
                            hashtags = "#TechReview #WirelessMic #CreatorGear",
                            voiceOverNotes = "Direct comparison clip without noise reduction first",
                            thumbnailIdea = "Holding mic close to camera with 'WORTH IT?' badge",
                            createdAtMillis = now - 10 * dayMs,
                            updatedAtMillis = now - 4 * dayMs,
                            syncedAtMillis = null
                        )
                    )
                )
            }

            if (captionDao.count() == 0) {
                captionDao.upsertAll(
                    listOf(
                        CaptionTemplateEntity(
                            id = "seed_cap_1",
                            title = "Reels Engagement Hook + Save CTA",
                            platform = PlatformType.INSTAGRAM.name,
                            content = "ही trick नक्की save करून ठेवा, नंतर नक्की कामी येईल! 📌\n\nतुम्हाला यातला कोणता point सर्वात जास्त आवडला? Comment मध्ये सांगा 👇\n\nदररोज अशाच practical tips साठी Follow करा! ✨",
                            isFavorite = true,
                            updatedAtMillis = now
                        ),
                        CaptionTemplateEntity(
                            id = "seed_cap_2",
                            title = "YouTube Video Standard Description",
                            platform = PlatformType.YOUTUBE.name,
                            content = "या व्हिडिओमध्ये आपण सविस्तर पाहिलं आहे की...\n\n⏱️ Timestamps:\n00:00 - Introduction\n01:15 - Main Topic\n05:30 - Pro Tips & Conclusion\n\n📩 Business Inquiries: hello@yourchannel.com\n📱 Instagram: @yourhandle\n\nव्हिडिओ आवडल्यास Like, Share आणि Subscribe करायला विसरू नका!",
                            isFavorite = true,
                            updatedAtMillis = now - 1000L
                        )
                    )
                )
            }

            if (hashtagDao.count() == 0) {
                hashtagDao.upsertAll(
                    listOf(
                        HashtagGroupEntity(
                            id = "seed_tag_1",
                            name = "Marathi Tech & AI",
                            category = ScriptCategory.TECH.name,
                            hashtags = "#MarathiTech #TechInMarathi #AITools #CreatorEconomy #InstagramReels #TechTips",
                            updatedAtMillis = now
                        ),
                        HashtagGroupEntity(
                            id = "seed_tag_2",
                            name = "YouTube Growth & Tutorials",
                            category = ScriptCategory.EDUCATION.name,
                            hashtags = "#YouTubeCreator #ContentCreation #VideoEditingTips #CreatorLife #LearnOnYouTube",
                            updatedAtMillis = now - 1000L
                        ),
                        HashtagGroupEntity(
                            id = "seed_tag_3",
                            name = "Viral Reels Mix",
                            category = ScriptCategory.TRENDING.name,
                            hashtags = "#TrendingReels #ExplorePage #MarathiCreator #DailyReels #ViralContent",
                            updatedAtMillis = now - 2000L
                        )
                    )
                )
            }

            if (noteDao.count() == 0) {
                noteDao.upsertAll(
                    listOf(
                        CreatorNoteEntity(
                            id = "seed_note_1",
                            title = "नवीन Reel Idea: Mobile Photography 3 Hacks",
                            content = "Sunlit window portrait + 0.5x wide angle low shot + grid lines rule of thirds.",
                            type = NoteType.CONTENT_IDEA.name,
                            platform = PlatformType.INSTAGRAM.name,
                            isPinned = true,
                            linkedScriptId = null,
                            createdAtMillis = now - dayMs,
                            updatedAtMillis = now - dayMs
                        ),
                        CreatorNoteEntity(
                            id = "seed_note_2",
                            title = "Trending Topic: Offline AI Apps on Android",
                            content = "लोक internet शिवाय चालणारे AI apps शोधत आहेत — या आठवड्यात fast reel करता येईल.",
                            type = NoteType.TRENDING_TOPIC.name,
                            platform = PlatformType.BOTH.name,
                            isPinned = true,
                            linkedScriptId = null,
                            createdAtMillis = now - 2 * dayMs,
                            updatedAtMillis = now - 2 * dayMs
                        ),
                        CreatorNoteEntity(
                            id = "seed_note_3",
                            title = "Thumbnail Idea: High-Contrast Arrow + Reaction",
                            content = "3 words max in bold Marathi/English + bright yellow outline on subject.",
                            type = NoteType.THUMBNAIL_IDEA.name,
                            platform = PlatformType.YOUTUBE.name,
                            isPinned = false,
                            linkedScriptId = null,
                            createdAtMillis = now - 3 * dayMs,
                            updatedAtMillis = now - 3 * dayMs
                        )
                    )
                )
            }

            seeded = true
        }
    }
}
