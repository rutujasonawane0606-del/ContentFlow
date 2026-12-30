package com.contentflow.app.platform

import com.contentflow.app.domain.model.AuthResult
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CloudSyncBundle
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.Script
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.ConcurrentHashMap

class DesktopClipboardHelper : ClipboardHelper {
    override fun copyText(label: String, text: String) {
        runCatching {
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            clipboard.setContents(StringSelection(text), null)
        }
    }
}

class DesktopShareHelper(
    private val clipboardHelper: ClipboardHelper
) : ShareHelper {
    override fun shareText(title: String, text: String) {
        clipboardHelper.copyText(title, text)
    }

    override fun shareScriptPdf(script: Script) {
        val exportDir = File(System.getProperty("user.home"), "ContentFlowExports").apply { mkdirs() }
        val safeName = script.title
            .ifBlank { "contentflow_script" }
            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
            .take(40)
            .trim('_')
            .ifBlank { "contentflow_script" }
        val outFile = File(exportDir, "$safeName.html")
        val html = buildString {
            appendLine("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>${escapeHtml(script.title)}</title>")
            appendLine("<style>body{font-family:sans-serif;max-width:740px;margin:40px auto;line-height:1.6;color:#16192C;}")
            appendLine(".banner{background:#6C60F5;color:#fff;padding:16px 20px;border-radius:10px;font-weight:bold;font-size:20px;}")
            appendLine(".meta{color:#5D667D;font-size:14px;margin:12px 0 20px;border-bottom:1px solid #E2E6F2;padding-bottom:12px;}")
            appendLine("h3{color:#554AE0;margin-top:20px;font-size:13px;letter-spacing:0.6px;}")
            appendLine("pre{white-space:pre-wrap;font-family:inherit;background:#F8F9FC;padding:14px;border-radius:8px;border:1px solid #E2E6F2;}</style></head><body>")
            appendLine("<div class='banner'>ContentFlow &bull; Script Brief</div>")
            appendLine("<h1>${escapeHtml(script.title.ifBlank { "Untitled Script" })}</h1>")
            appendLine("<div class='meta'>Platform: ${escapeHtml(script.platform.label)} | Stage: ${script.status.stepNumber}. ${escapeHtml(script.status.label)}")
            if (script.editorName.isNotBlank()) append(" | Editor: ${escapeHtml(script.editorName)}")
            appendLine("</div>")
            if (script.description.isNotBlank()) appendLine("<h3>SUMMARY</h3><pre>${escapeHtml(script.description)}</pre>")
            if (script.body.isNotBlank()) appendLine("<h3>FULL SCRIPT</h3><pre>${escapeHtml(script.body)}</pre>")
            if (script.voiceOverNotes.isNotBlank()) appendLine("<h3>VOICE-OVER NOTES</h3><pre>${escapeHtml(script.voiceOverNotes)}</pre>")
            if (script.thumbnailIdea.isNotBlank()) appendLine("<h3>THUMBNAIL IDEA</h3><pre>${escapeHtml(script.thumbnailIdea)}</pre>")
            if (script.instagramCaption.isNotBlank()) appendLine("<h3>${escapeHtml(script.platform.label.uppercase())} CAPTION / POST</h3><pre>${escapeHtml(script.instagramCaption)}</pre>")
            if (script.youtubeDescription.isNotBlank()) appendLine("<h3>DETAILED DESCRIPTION</h3><pre>${escapeHtml(script.youtubeDescription)}</pre>")
            if (script.links.isNotBlank()) appendLine("<h3>LINKS & REFERENCES</h3><pre>${escapeHtml(script.links)}</pre>")
            if (script.hashtags.isNotBlank()) appendLine("<h3>HASHTAGS</h3><pre>${escapeHtml(script.hashtags)}</pre>")
            appendLine("</body></html>")
        }
        outFile.writeText(html, Charsets.UTF_8)
        runCatching {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(outFile)
            }
        }
    }

    override fun sendEmail(to: String, subject: String, body: String): Boolean {
        val cleanRecipient = to.trim()
        if (cleanRecipient.isBlank()) return false
        val encodedSubject = java.net.URLEncoder.encode(subject, "UTF-8").replace("+", "%20")
        val encodedBody = java.net.URLEncoder.encode(body, "UTF-8").replace("+", "%20")
        openUrl("mailto:$cleanRecipient?subject=$encodedSubject&body=$encodedBody")
        return true
    }

    override fun openUrl(url: String) {
        val cleaned = url.trim()
        if (cleaned.isBlank()) return
        val lower = cleaned.lowercase()
        val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(lower)
        val isMailTo = lower.startsWith("mailto:")
        val isHttp = lower.startsWith("http://") || lower.startsWith("https://")
        if (hasScheme && !isMailTo && !isHttp) return
        val normalized = if (hasScheme) cleaned else "https://$cleaned"
        runCatching {
            val parsed = URI(normalized)
            if (isMailTo) {
                if (parsed.schemeSpecificPart.isNullOrBlank()) return@runCatching
            } else {
                if (parsed.host.isNullOrBlank()) return@runCatching
            }
            if (Desktop.isDesktopSupported()) {
                val desktop = Desktop.getDesktop()
                if (isMailTo && desktop.isSupported(Desktop.Action.MAIL)) {
                    desktop.mail(parsed)
                } else {
                    desktop.browse(parsed)
                }
            }
        }
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}

class DesktopReminderScheduler : ReminderScheduler {
    private val timer = Timer("ContentFlowReminders", true)
    private val tasks = ConcurrentHashMap<String, TimerTask>()

    override fun scheduleReminder(
        scriptId: String,
        title: String,
        platformLabel: String,
        triggerAtMillis: Long
    ) {
        cancelReminder(scriptId)
        val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(5_000L)
        val task = object : TimerTask() {
            override fun run() {
                println("[ContentFlow Reminder] ($platformLabel): $title")
            }
        }
        tasks[scriptId] = task
        timer.schedule(task, delayMs)
    }

    override fun cancelReminder(scriptId: String) {
        tasks.remove(scriptId)?.cancel()
    }
}

class DesktopCloudSyncService : CloudSyncService {
    override val syncStatus: StateFlow<CloudSyncStatus> = MutableStateFlow(CloudSyncStatus()).asStateFlow()
    override fun isCloudConfigured(): Boolean = false
    override suspend fun syncScript(script: Script): Boolean = false
    override suspend fun deleteScript(scriptId: String): Boolean = false
    override suspend fun syncCaption(caption: CaptionTemplate): Boolean = false
    override suspend fun deleteCaption(captionId: String): Boolean = false
    override suspend fun syncHashtagGroup(group: HashtagGroup): Boolean = false
    override suspend fun deleteHashtagGroup(groupId: String): Boolean = false
    override suspend fun syncNote(note: CreatorNote): Boolean = false
    override suspend fun deleteNote(noteId: String): Boolean = false
    override suspend fun syncLink(link: CreatorLink): Boolean = false
    override suspend fun deleteLink(linkId: String): Boolean = false
    override suspend fun fetchAllFromCloud(): CloudSyncBundle? = null
    override suspend fun deleteAllUserData(): Boolean = false
}

class DesktopAuthService : AuthService {
    private val _currentUser = MutableStateFlow<AuthUser?>(null)
    override val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    override fun isFirebaseAuthConfigured(): Boolean = false
    override fun isGoogleSignInConfigured(): Boolean = false

    override suspend fun signInWithEmail(email: String, password: String): AuthResult {
        return AuthResult.Error("Firebase Login is active on Android. Desktop runs in offline SQLite mode.")
    }

    override suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult {
        return AuthResult.Error("Firebase Sign Up is active on Android. Desktop runs in offline SQLite mode.")
    }

    override suspend fun signInWithGoogle(): AuthResult {
        return AuthResult.Error("Google Sign-In is available on Android.")
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        return AuthResult.Error("Password reset is available on Android.")
    }

    override suspend fun signOut() {
        _currentUser.value = null
    }

    override suspend fun deleteAccount(): AuthResult {
        _currentUser.value = null
        return AuthResult.Error("Account deletion is available on Android.")
    }
}

class DesktopVoiceInputHelper : VoiceInputHelper {
    private val _state = MutableStateFlow(VoiceInputState(isSupported = false))
    override val state: StateFlow<VoiceInputState> = _state.asStateFlow()
    override fun isAvailable(): Boolean = false
    override fun startListening(languageTag: String, onFinalText: (String) -> Unit) = Unit
    override fun stopListening() = Unit
    override fun clearError() = Unit
}


class DesktopPrompterSettingsStore : PrompterSettingsStore {
    private val json = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val settingsFile = java.io.File(
        System.getProperty("user.home"),
        ".contentflow/prompter_settings.json"
    )
    private val state = MutableStateFlow(loadInitial())

    override val settings: kotlinx.coroutines.flow.Flow<com.contentflow.app.domain.model.PrompterSettings> =
        state.asStateFlow()

    override suspend fun updateSettings(
        transform: (com.contentflow.app.domain.model.PrompterSettings) -> com.contentflow.app.domain.model.PrompterSettings
    ) {
        val updated = transform(state.value)
        state.value = updated
        runCatching {
            settingsFile.parentFile?.mkdirs()
            settingsFile.writeText(json.encodeToString(updated))
        }
    }

    private fun loadInitial(): com.contentflow.app.domain.model.PrompterSettings {
        if (!settingsFile.exists()) return com.contentflow.app.domain.model.PrompterSettings()
        return runCatching {
            json.decodeFromString<com.contentflow.app.domain.model.PrompterSettings>(
                settingsFile.readText()
            )
        }.getOrDefault(com.contentflow.app.domain.model.PrompterSettings())
    }
}
