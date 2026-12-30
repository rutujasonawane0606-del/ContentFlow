package com.contentflow.app.platform

import com.contentflow.app.domain.model.AuthResult
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CloudSyncBundle
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.Script
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

interface ClipboardHelper {
    fun copyText(label: String, text: String)
}

interface ShareHelper {
    fun shareText(title: String, text: String)
    fun shareScriptPdf(script: Script)
    fun openUrl(url: String)
    fun sendEmail(to: String, subject: String, body: String): Boolean {
        openUrl("mailto:$to")
        return false
    }
}

interface ReminderScheduler {
    fun scheduleReminder(
        scriptId: String,
        title: String,
        platformLabel: String,
        triggerAtMillis: Long
    )

    fun cancelReminder(scriptId: String)
}

data class CloudSyncStatus(
    val isSyncing: Boolean = false,
    val lastError: String? = null,
    val lastSyncedAtMillis: Long? = null
)

interface CloudSyncService {
    val syncStatus: StateFlow<CloudSyncStatus>
    fun isCloudConfigured(): Boolean
    fun lastSyncError(): String? = null
    fun resetStatus() {}
    suspend fun syncScript(script: Script): Boolean
    suspend fun deleteScript(scriptId: String): Boolean
    suspend fun syncCaption(caption: CaptionTemplate): Boolean
    suspend fun deleteCaption(captionId: String): Boolean
    suspend fun syncHashtagGroup(group: HashtagGroup): Boolean
    suspend fun deleteHashtagGroup(groupId: String): Boolean
    suspend fun syncNote(note: CreatorNote): Boolean
    suspend fun deleteNote(noteId: String): Boolean
    suspend fun syncLink(link: CreatorLink): Boolean
    suspend fun deleteLink(linkId: String): Boolean
    suspend fun fetchAllFromCloud(): CloudSyncBundle?
    suspend fun deleteAllUserData(): Boolean
}

interface AuthService {
    val currentUser: StateFlow<AuthUser?>
    fun isFirebaseAuthConfigured(): Boolean
    fun isGoogleSignInConfigured(): Boolean
    suspend fun signInWithEmail(email: String, password: String): AuthResult
    suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult
    suspend fun signInWithGoogle(): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun signOut()
    suspend fun deleteAccount(): AuthResult
    fun isRecentSignInRequiredForDelete(): Boolean = false
}

object IdGenerator {
    private val chars = "abcdefghijklmnopqrstuvwxyz0123456789"

    fun newId(prefix: String = "cf"): String {
        val now = PlatformTime.currentTimeMillis()
        val suffix = buildString {
            repeat(6) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
        return "${prefix}_${now}_$suffix"
    }
}

object ReminderDeepLinkBus {
    const val EXTRA_SCRIPT_ID = "extra_script_id"

    private val _pendingScriptId = MutableStateFlow<String?>(null)
    val pendingScriptId: StateFlow<String?> = _pendingScriptId.asStateFlow()

    fun emit(scriptId: String?) {
        if (!scriptId.isNullOrBlank()) {
            _pendingScriptId.value = scriptId
        }
    }

    fun consume() {
        _pendingScriptId.value = null
    }
}

enum class VoiceLanguage(val tag: String, val label: String) {
    ENGLISH("en-IN", "English"),
    MARATHI("mr-IN", "मराठी"),
    HINDI("hi-IN", "हिन्दी")
}

data class VoiceInputState(
    val isSupported: Boolean = false,
    val isListening: Boolean = false,
    val partialText: String = "",
    val errorMessage: String? = null
)

interface VoiceInputHelper {
    val state: StateFlow<VoiceInputState>
    fun isAvailable(): Boolean
    fun startListening(languageTag: String, onFinalText: (String) -> Unit)
    fun stopListening()
    fun clearError()
}

interface PrompterSettingsStore {
    val settings: Flow<PrompterSettings>
    suspend fun updateSettings(transform: (PrompterSettings) -> PrompterSettings)
}
