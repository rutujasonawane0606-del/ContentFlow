package com.contentflow.app.platform

import com.contentflow.app.domain.model.AuthResult
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CloudSyncBundle
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.Script
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.UIKit.UIPasteboard

class IosClipboardHelper : ClipboardHelper {
    override fun copyText(label: String, text: String) {
        UIPasteboard.generalPasteboard.string = text
    }
}

class IosShareHelper : ShareHelper {
    override fun shareText(title: String, text: String) {
        UIPasteboard.generalPasteboard.string = text
    }

    override fun shareScriptPdf(script: Script) {
        UIPasteboard.generalPasteboard.string = "${script.title}\n\n${script.body}"
    }
}

class IosReminderScheduler : ReminderScheduler {
    override fun scheduleReminder(
        scriptId: String,
        title: String,
        platformLabel: String,
        triggerAtMillis: Long
    ) {
        // Ready to wire UNUserNotificationCenter when building the iOS target on Xcode
    }

    override fun cancelReminder(scriptId: String) = Unit
}

class IosCloudSyncService : CloudSyncService {
    override fun isCloudConfigured(): Boolean = false
    override suspend fun syncScript(script: Script): Boolean = false
    override suspend fun deleteScript(scriptId: String): Boolean = false
    override suspend fun syncCaption(caption: CaptionTemplate): Boolean = false
    override suspend fun syncHashtagGroup(group: HashtagGroup): Boolean = false
    override suspend fun syncNote(note: CreatorNote): Boolean = false
    override suspend fun fetchAllFromCloud(): CloudSyncBundle? = null
}

class IosAuthService : AuthService {
    private val _currentUser = MutableStateFlow<AuthUser?>(null)
    override val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    override fun isFirebaseAuthConfigured(): Boolean = false
    override fun isGoogleSignInConfigured(): Boolean = false
    override suspend fun signInWithEmail(email: String, password: String) =
        AuthResult.Error("Firebase iOS SDK can be wired in Xcode.")
    override suspend fun signUpWithEmail(name: String, email: String, password: String) =
        AuthResult.Error("Firebase iOS SDK can be wired in Xcode.")
    override suspend fun signInWithGoogle() =
        AuthResult.Error("Google Sign-In for iOS can be wired in Xcode.")
    override suspend fun sendPasswordReset(email: String) =
        AuthResult.Error("Password reset requires Firebase iOS SDK.")
    override suspend fun signOut() {
        _currentUser.value = null
    }
}
