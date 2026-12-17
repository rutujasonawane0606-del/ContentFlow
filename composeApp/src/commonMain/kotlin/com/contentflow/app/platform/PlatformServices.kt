package com.contentflow.app.platform

import com.contentflow.app.domain.model.AuthResult
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CloudSyncBundle
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.Script
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

interface ClipboardHelper {
    fun copyText(label: String, text: String)
}

interface ShareHelper {
    fun shareText(title: String, text: String)
    fun shareScriptPdf(script: Script)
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

interface CloudSyncService {
    fun isCloudConfigured(): Boolean
    suspend fun syncScript(script: Script): Boolean
    suspend fun deleteScript(scriptId: String): Boolean
    suspend fun syncCaption(caption: CaptionTemplate): Boolean
    suspend fun syncHashtagGroup(group: HashtagGroup): Boolean
    suspend fun syncNote(note: CreatorNote): Boolean
    suspend fun fetchAllFromCloud(): CloudSyncBundle?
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
