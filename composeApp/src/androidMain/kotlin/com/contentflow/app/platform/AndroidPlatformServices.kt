package com.contentflow.app.platform

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.contentflow.app.domain.model.AuthResult
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.domain.model.CaptionTemplate
import com.contentflow.app.domain.model.CloudSyncBundle
import com.contentflow.app.domain.model.CreatorLink
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.LinkCategory
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.contentflow.app.data.repository.CreatorRepository
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.koin.core.context.GlobalContext
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference

object ReminderNotificationChannel {
    const val CHANNEL_ID = "contentflow_reminders_v2"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Content Publishing Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Exact-time alerts for scheduled content & publishing reminders"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}

object GoogleSignInBridge {
    private var activityRef: WeakReference<Activity>? = null
    private var launcher: ((Intent) -> Unit)? = null
    private var pendingTokenDeferred: CompletableDeferred<Result<String>>? = null

    fun attach(activity: Activity, launchIntent: (Intent) -> Unit) {
        activityRef = WeakReference(activity)
        launcher = launchIntent
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
            launcher = null
            pendingTokenDeferred?.cancel()
            pendingTokenDeferred = null
        }
    }

    suspend fun requestIdToken(context: Context, webClientId: String): Result<String> {
        val activeLauncher = launcher
            ?: return Result.failure(IllegalStateException("Activity launcher is not ready."))

        pendingTokenDeferred?.cancel()
        val deferred = CompletableDeferred<Result<String>>()
        pendingTokenDeferred = deferred

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(activityRef?.get() ?: context, gso)
        activeLauncher(client.signInIntent)
        return deferred.await()
    }

    fun onActivityResult(resultCode: Int, data: Intent?) {
        val deferred = pendingTokenDeferred ?: return
        pendingTokenDeferred = null
        if (resultCode != Activity.RESULT_OK || data == null) {
            deferred.complete(Result.failure(IllegalStateException("Google sign-in cancelled.")))
            return
        }
        runCatching {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
            val token = account.idToken
                ?: throw IllegalStateException("Google ID token missing. Check SHA-1 & Web Client ID in Firebase Console.")
            token
        }.fold(
            onSuccess = { deferred.complete(Result.success(it)) },
            onFailure = { deferred.complete(Result.failure(it)) }
        )
    }
}

class AndroidAuthService(
    private val context: Context
) : AuthService {

    private val _currentUser = MutableStateFlow<AuthUser?>(null)
    override val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    init {
        if (isFirebaseAuthConfigured()) {
            runCatching {
                val auth = FirebaseAuth.getInstance()
                _currentUser.value = auth.currentUser?.toAuthUser()
                auth.addAuthStateListener { firebaseAuth ->
                    _currentUser.value = firebaseAuth.currentUser?.toAuthUser()
                }
            }
        }
    }

    override fun isFirebaseAuthConfigured(): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    override fun isGoogleSignInConfigured(): Boolean {
        if (!isFirebaseAuthConfigured()) return false
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return id != 0
    }

    override fun isRecentSignInRequiredForDelete(): Boolean {
        if (!isFirebaseAuthConfigured()) return false
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return false
        val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
        if (lastSignIn <= 0L) return false
        return (System.currentTimeMillis() - lastSignIn) > 4 * 60 * 1000L
    }

    override suspend fun signInWithEmail(email: String, password: String): AuthResult {
        if (!isFirebaseAuthConfigured()) {
            return AuthResult.Error("Add androidApp/google-services.json to enable Firebase Login.")
        }
        return runCatching {
            val result = FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(email.trim(), password)
                .await()
            val user = result.user?.toAuthUser()
                ?: throw IllegalStateException("Unable to load signed-in account.")
            _currentUser.value = user
            AuthResult.Success(user)
        }.getOrElse { err ->
            AuthResult.Error(err.localizedMessage ?: "Sign in failed.")
        }
    }

    override suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult {
        if (!isFirebaseAuthConfigured()) {
            return AuthResult.Error("Add androidApp/google-services.json to enable Firebase Sign Up.")
        }
        return runCatching {
            val auth = FirebaseAuth.getInstance()
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = result.user
                ?: throw IllegalStateException("Unable to create account.")
            if (name.isNotBlank()) {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(name.trim())
                    .build()
                firebaseUser.updateProfile(profileUpdates).await()
            }
            val user = firebaseUser.toAuthUser().copy(
                displayName = name.trim().ifBlank { firebaseUser.displayName ?: "" }
            )
            _currentUser.value = user
            AuthResult.Success(user)
        }.getOrElse { err ->
            AuthResult.Error(err.localizedMessage ?: "Account creation failed.")
        }
    }

    override suspend fun signInWithGoogle(): AuthResult {
        if (!isFirebaseAuthConfigured()) {
            return AuthResult.Error("Add androidApp/google-services.json to enable Google Sign-In.")
        }
        val webClientResId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (webClientResId == 0) {
            return AuthResult.Error("Enable Google Sign-In in Firebase Console & re-download google-services.json.")
        }
        val webClientId = context.getString(webClientResId)
        val tokenResult = GoogleSignInBridge.requestIdToken(context, webClientId)
        val idToken = tokenResult.getOrElse { err ->
            return AuthResult.Error(err.localizedMessage ?: "Google Sign-In failed.")
        }
        return runCatching {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = FirebaseAuth.getInstance().signInWithCredential(credential).await()
            val user = result.user?.toAuthUser()
                ?: throw IllegalStateException("Google authentication succeeded but user missing.")
            _currentUser.value = user
            AuthResult.Success(user)
        }.getOrElse { err ->
            AuthResult.Error(err.localizedMessage ?: "Firebase Google auth failed.")
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        if (!isFirebaseAuthConfigured()) {
            return AuthResult.Error("Firebase is not configured.")
        }
        return runCatching {
            FirebaseAuth.getInstance().sendPasswordResetEmail(email.trim()).await()
            AuthResult.Success(
                AuthUser(uid = "", email = email.trim(), displayName = "")
            )
        }.getOrElse { err ->
            AuthResult.Error(err.localizedMessage ?: "Could not send password reset email.")
        }
    }

    override suspend fun signOut() {
        runCatching {
            if (isFirebaseAuthConfigured()) {
                FirebaseAuth.getInstance().signOut()
            }
            val webClientResId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (webClientResId != 0) {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(context.getString(webClientResId))
                    .requestEmail()
                    .build()
                GoogleSignIn.getClient(context, gso).signOut().await()
            }
        }
        _currentUser.value = null
    }

    override suspend fun deleteAccount(): AuthResult {
        if (!isFirebaseAuthConfigured()) {
            return AuthResult.Error("Firebase is not configured.")
        }
        val firebaseUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: return AuthResult.Error("No signed-in account found.")
        return runCatching {
            val snapshot = firebaseUser.toAuthUser()
            firebaseUser.delete().await()
            signOut()
            AuthResult.Success(snapshot)
        }.getOrElse { err ->
            val msg = if (err is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                "Security check: Please tap Sign Out and Sign In again, then tap Delete Account."
            } else {
                err.localizedMessage ?: "Failed to delete account."
            }
            AuthResult.Error(msg)
        }
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName.orEmpty()
    )
}

class AndroidClipboardHelper(
    private val context: Context
) : ClipboardHelper {
    override fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

class AndroidShareHelper(
    private val context: Context
) : ShareHelper {
    override fun shareText(title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Script").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    override fun shareScriptPdf(script: Script) {
        runCatching {
            val pdfFile = generateScriptPdfFile(script)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, script.title.ifBlank { "ContentFlow Script" })
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Script PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }

    override fun sendEmail(to: String, subject: String, body: String): Boolean {
        val cleanRecipient = to.trim()
        if (cleanRecipient.isBlank()) return false

        val sendToIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(cleanRecipient))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val primaryIntent = runCatching {
            val matches = context.packageManager.queryIntentActivities(sendToIntent, 0)
            when {
                matches.size == 1 -> sendToIntent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                matches.size > 1 -> Intent.createChooser(sendToIntent, "Send Email").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                else -> null
            }
        }.getOrNull()

        if (primaryIntent != null) {
            val launched = runCatching {
                context.startActivity(primaryIntent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }

        val mailtoUri = Uri.parse(
            "mailto:${Uri.encode(cleanRecipient)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        val fallbackLaunched = listOf(Intent.ACTION_SENDTO, Intent.ACTION_VIEW).any { action ->
            runCatching {
                val intent = Intent(action, mailtoUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
        if (fallbackLaunched) return true

        val rfcIntent = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(cleanRecipient))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return runCatching {
            val chooser = Intent.createChooser(rfcIntent, "Send Email").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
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
        val parsed = runCatching { Uri.parse(normalized) }.getOrNull() ?: return
        val scheme = parsed.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            if (parsed.host.isNullOrBlank()) return
            runCatching {
                val viewIntent = Intent(Intent.ACTION_VIEW, parsed).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(viewIntent)
            }
        } else if (scheme == "mailto") {
            val rawPart = parsed.schemeSpecificPart.orEmpty()
            val recipient = rawPart.substringBefore('?').trim()
            if (recipient.isBlank()) return
            val subject = runCatching { parsed.getQueryParameter("subject").orEmpty() }.getOrDefault("")
            val body = runCatching { parsed.getQueryParameter("body").orEmpty() }.getOrDefault("")
            sendEmail(recipient, subject, body)
        }
    }

    private fun generateScriptPdfFile(script: Script): File {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42
        val contentWidth = pageWidth - margin * 2

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var yPos = margin.toFloat()

        val bannerPaint = Paint().apply { color = Color.parseColor("#6C60F5") }
        val bannerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#554AE0")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16192C")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5D667D")
            textSize = 10.5f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 11.5f
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E2E6F2")
            strokeWidth = 1f
        }

        fun newPage() {
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            yPos = margin.toFloat()
        }

        fun ensureSpace(neededHeight: Float) {
            if (yPos + neededHeight > pageHeight - margin) {
                newPage()
            }
        }

        fun drawWrappedText(text: String, paint: TextPaint, extraBottom: Float = 8f) {
            if (text.isBlank()) return
            val paragraphs = text.split("\n")
            for (paragraph in paragraphs) {
                val lineText = if (paragraph.isBlank()) " " else paragraph
                val layout = StaticLayout.Builder.obtain(lineText, 0, lineText.length, paint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
                    .build()

                for (i in 0 until layout.lineCount) {
                    val lineTop = layout.getLineTop(i)
                    val lineBottom = layout.getLineBottom(i)
                    val lineHeight = (lineBottom - lineTop).toFloat()
                    ensureSpace(lineHeight + 4f)
                    val start = layout.getLineStart(i)
                    val end = layout.getLineEnd(i)
                    val lineSlice = lineText.substring(start, end)
                    canvas.drawText(lineSlice, margin.toFloat(), yPos - paint.ascent(), paint)
                    yPos += lineHeight
                }
            }
            yPos += extraBottom
        }

        canvas.drawRoundRect(
            margin.toFloat(),
            yPos,
            (pageWidth - margin).toFloat(),
            yPos + 46f,
            10f,
            10f,
            bannerPaint
        )
        canvas.drawText("ContentFlow  •  Script Brief", margin + 16f, yPos + 29f, bannerTitlePaint)
        yPos += 62f

        drawWrappedText(script.title.ifBlank { "Untitled Script" }, headingPaint, 6f)
        val metaLine = buildString {
            append("Platform: ${script.platform.label}")
            append("   |   Stage: ${script.status.stepNumber}. ${script.status.label}")
            append("   |   Category: ${script.category.label}")
        }
        drawWrappedText(metaLine, metaPaint, 4f)

        val secondMeta = buildString {
            if (script.editorName.isNotBlank()) append("Editor: ${script.editorName}")
            script.publishingDateMillis?.let {
                if (isNotEmpty()) append("   |   ")
                append("Schedule: ${DateFormatter.formatDate(it)} at ${DateFormatter.formatTime12Hour(it)}")
            }
        }
        if (secondMeta.isNotBlank()) {
            drawWrappedText(secondMeta, metaPaint, 8f)
        }

        canvas.drawLine(margin.toFloat(), yPos, (pageWidth - margin).toFloat(), yPos, dividerPaint)
        yPos += 14f

        fun drawSection(header: String, content: String) {
            if (content.isBlank()) return
            ensureSpace(34f)
            drawWrappedText(header, sectionTitlePaint, 3f)
            drawWrappedText(content, bodyPaint, 12f)
        }

        drawSection("SUMMARY", script.description)
        drawSection("FULL SCRIPT", script.body)
        drawSection("VOICE-OVER NOTES", script.voiceOverNotes)
        drawSection("THUMBNAIL IDEA", script.thumbnailIdea)
        drawSection("${script.platform.label.uppercase()} CAPTION / POST", script.instagramCaption)
        drawSection("DETAILED DESCRIPTION", script.youtubeDescription)
        drawSection("LINKS & REFERENCES", script.links)
        drawSection("HASHTAGS", script.hashtags)

        document.finishPage(page)

        val dir = File(context.cacheDir, "shared_scripts").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
        dir.listFiles()?.forEach { old ->
            if (old.isFile && old.lastModified() < cutoff) {
                runCatching { old.delete() }
            }
        }
        val safeName = script.title
            .ifBlank { "contentflow_script" }
            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
            .take(40)
            .trim('_')
            .ifBlank { "contentflow_script" }
        val outFile = File(dir, "$safeName.pdf")
        FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
        }
        document.close()
        return outFile
    }
}

object ReminderNotificationHelper {
    const val ACTION_FIRE_REMINDER = "com.contentflow.app.ACTION_FIRE_REMINDER"
    const val ACTION_MARK_SENT = "com.contentflow.app.ACTION_MARK_SENT"
    const val ACTION_SNOOZE_30M = "com.contentflow.app.ACTION_SNOOZE_30M"
    const val EXTRA_SCRIPT_ID = "extra_script_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_PLATFORM = "extra_platform"

    fun showNotification(
        context: Context,
        scriptId: String,
        title: String,
        platformLabel: String
    ) {
        ReminderNotificationChannel.ensureCreated(context)
        val notificationId = scriptId.hashCode()

        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                putExtra(ReminderDeepLinkBus.EXTRA_SCRIPT_ID, scriptId)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        val contentPendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                notificationId,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val markSentIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_MARK_SENT
            putExtra(EXTRA_SCRIPT_ID, scriptId)
        }
        val markSentPendingIntent = PendingIntent.getBroadcast(
            context,
            ("${scriptId}_sent").hashCode(),
            markSentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE_30M
            putExtra(EXTRA_SCRIPT_ID, scriptId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_PLATFORM, platformLabel)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            ("${scriptId}_snooze").hashCode(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderNotificationChannel.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Publishing Reminder ($platformLabel)")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title\nScheduled time reached — tap to open or mark as Sent."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Mark as Sent", markSentPendingIntent)
            .addAction(0, "Snooze 30m", snoozePendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching {
            manager.notify(notificationId, notification)
        }
    }

    fun dismissNotification(context: Context, scriptId: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(scriptId.hashCode())
    }
}

class AndroidReminderScheduler(
    private val context: Context
) : ReminderScheduler {
    override fun scheduleReminder(
        scriptId: String,
        title: String,
        platformLabel: String,
        triggerAtMillis: Long
    ) {
        val targetAt = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 3_000L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(
            scriptId = scriptId,
            title = title,
            platformLabel = platformLabel,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetAt, pendingIntent)
            }
        }
    }

    override fun cancelReminder(scriptId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(
            scriptId = scriptId,
            title = "",
            platformLabel = "",
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork("script_reminder_$scriptId")
        }
    }

    private fun buildAlarmPendingIntent(
        scriptId: String,
        title: String,
        platformLabel: String,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderNotificationHelper.ACTION_FIRE_REMINDER
            putExtra(ReminderNotificationHelper.EXTRA_SCRIPT_ID, scriptId)
            putExtra(ReminderNotificationHelper.EXTRA_TITLE, title)
            putExtra(ReminderNotificationHelper.EXTRA_PLATFORM, platformLabel)
        }
        return PendingIntent.getBroadcast(
            context,
            ("${scriptId}_alarm").hashCode(),
            intent,
            flags
        )
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scriptId = intent.getStringExtra(ReminderNotificationHelper.EXTRA_SCRIPT_ID) ?: return
        val title = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TITLE) ?: "Scheduled Content"
        val platform = intent.getStringExtra(ReminderNotificationHelper.EXTRA_PLATFORM) ?: "ContentFlow"
        val action = intent.action ?: ReminderNotificationHelper.ACTION_FIRE_REMINDER

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = GlobalContext.getOrNull()?.get<CreatorRepository>()
                when (action) {
                    ReminderNotificationHelper.ACTION_MARK_SENT -> {
                        repo?.markScriptSent(scriptId)
                        ReminderNotificationHelper.dismissNotification(context, scriptId)
                    }
                    ReminderNotificationHelper.ACTION_SNOOZE_30M -> {
                        ReminderNotificationHelper.dismissNotification(context, scriptId)
                        val snoozeAt = System.currentTimeMillis() + 30L * 60L * 1000L
                        val existing = repo?.getScriptById(scriptId)
                        if (existing != null && !existing.isSentOrUsed) {
                            repo.saveScript(
                                existing.copy(
                                    publishingDateMillis = snoozeAt,
                                    reminderEnabled = true,
                                    reminderSentAtMillis = null
                                )
                            )
                        } else {
                            AndroidReminderScheduler(context).scheduleReminder(scriptId, title, platform, snoozeAt)
                        }
                    }
                    else -> {
                        val existing = repo?.getScriptById(scriptId)
                        if (existing != null && existing.isSentOrUsed) {
                            return@launch
                        }
                        repo?.markReminderDelivered(scriptId)
                        ReminderNotificationHelper.showNotification(
                            context = context,
                            scriptId = scriptId,
                            title = existing?.title?.ifBlank { title } ?: title,
                            platformLabel = existing?.platform?.label ?: platform
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ALLOWED_BOOT_ACTIONS) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                GlobalContext.getOrNull()?.get<CreatorRepository>()?.reschedulePendingReminders()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val ALLOWED_BOOT_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}

class ContentReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val scriptId = inputData.getString(KEY_SCRIPT_ID) ?: "reminder"
        val title = inputData.getString(KEY_TITLE) ?: "Scheduled Content"
        val platform = inputData.getString(KEY_PLATFORM) ?: "ContentFlow"
        GlobalContext.getOrNull()?.get<CreatorRepository>()?.markReminderDelivered(scriptId)
        ReminderNotificationHelper.showNotification(applicationContext, scriptId, title, platform)
        return Result.success()
    }

    companion object {
        const val KEY_SCRIPT_ID = "script_id"
        const val KEY_TITLE = "title"
        const val KEY_PLATFORM = "platform"
    }
}

class AndroidCloudSyncService(
    private val context: Context
) : CloudSyncService {

    @Volatile
    private var lastErrorMessage: String? = null

    private val _syncStatus = MutableStateFlow(CloudSyncStatus())
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    override fun lastSyncError(): String? = lastErrorMessage

    override fun resetStatus() {
        lastErrorMessage = null
        _syncStatus.value = CloudSyncStatus()
    }

    private fun isFirebaseReady(): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun currentUid(): String? {
        if (!isFirebaseReady()) return null
        return runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    }

    private fun userCollection(name: String): CollectionReference? {
        val uid = currentUid() ?: return null
        return FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .collection(name)
    }

    override fun isCloudConfigured(): Boolean {
        return currentUid() != null
    }

    private fun formatFirestoreError(err: Throwable): String {
        return when (err) {
            is TimeoutCancellationException ->
                "Firebase server timeout. Saved locally — tap Sync Now when online."
            is FirebaseFirestoreException -> when (err.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Firestore permission denied. Check Firestore Rules for users/{userId}."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Firestore database not found. Create (default) Firestore Database in Firebase Console."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Internet or Firebase server unavailable. Saved locally — will retry."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Firebase session expired. Please Sign Out and Sign In again."
                else -> err.localizedMessage ?: "Firestore error (${err.code.name})."
            }
            else -> err.localizedMessage ?: "Firestore sync failed."
        }
    }

    private suspend fun runFirestoreWrite(opName: String, block: suspend () -> Unit): Boolean {
        _syncStatus.value = _syncStatus.value.copy(isSyncing = true)
        return try {
            withTimeout(15_000L) {
                block()
            }
            lastErrorMessage = null
            _syncStatus.value = CloudSyncStatus(
                isSyncing = false,
                lastError = null,
                lastSyncedAtMillis = System.currentTimeMillis()
            )
            true
        } catch (err: TimeoutCancellationException) {
            val formatted = formatFirestoreError(err)
            Log.e("ContentFlowSync", "$opName timeout: $formatted", err)
            lastErrorMessage = formatted
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false, lastError = formatted)
            false
        } catch (err: CancellationException) {
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false)
            throw err
        } catch (err: Throwable) {
            val formatted = formatFirestoreError(err)
            Log.e("ContentFlowSync", "$opName failed: $formatted", err)
            lastErrorMessage = formatted
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false, lastError = formatted)
            false
        }
    }

    override suspend fun syncScript(script: Script): Boolean {
        val col = userCollection("scripts")
        if (col == null) {
            val msg = "Not signed in to Firebase (or google-services.json missing)."
            lastErrorMessage = msg
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false, lastError = msg)
            return false
        }
        return runFirestoreWrite("syncScript(${script.id})") {
            val payload = mapOf(
                "id" to script.id,
                "title" to script.title,
                "description" to script.description,
                "body" to script.body,
                "status" to script.status.name,
                "platform" to script.platform.name,
                "category" to script.category.name,
                "editorName" to script.editorName,
                "publishingDateMillis" to script.publishingDateMillis,
                "reminderEnabled" to script.reminderEnabled,
                "isFavorite" to script.isFavorite,
                "isPinned" to script.isPinned,
                "instagramCaption" to script.instagramCaption,
                "youtubeDescription" to script.youtubeDescription,
                "hashtags" to script.hashtags,
                "links" to script.links,
                "voiceOverNotes" to script.voiceOverNotes,
                "thumbnailIdea" to script.thumbnailIdea,
                "createdAtMillis" to script.createdAtMillis,
                "updatedAtMillis" to script.updatedAtMillis,
                "sentAtMillis" to script.sentAtMillis,
                "reminderSentAtMillis" to script.reminderSentAtMillis
            )
            col.document(script.id).set(payload).await()
        }
    }

    override suspend fun deleteScript(scriptId: String): Boolean {
        val col = userCollection("scripts") ?: return false
        return runFirestoreWrite("deleteScript($scriptId)") { col.document(scriptId).delete().await() }
    }

    override suspend fun syncCaption(caption: CaptionTemplate): Boolean {
        val col = userCollection("captions") ?: return false
        return runFirestoreWrite("syncCaption(${caption.id})") {
            val payload = mapOf(
                "id" to caption.id,
                "title" to caption.title,
                "platform" to caption.platform.name,
                "content" to caption.content,
                "isFavorite" to caption.isFavorite,
                "updatedAtMillis" to caption.updatedAtMillis
            )
            col.document(caption.id).set(payload).await()
        }
    }

    override suspend fun deleteCaption(captionId: String): Boolean {
        val col = userCollection("captions") ?: return false
        return runFirestoreWrite("deleteCaption($captionId)") { col.document(captionId).delete().await() }
    }

    override suspend fun syncHashtagGroup(group: HashtagGroup): Boolean {
        val col = userCollection("hashtag_groups") ?: return false
        return runFirestoreWrite("syncHashtagGroup(${group.id})") {
            val payload = mapOf(
                "id" to group.id,
                "name" to group.name,
                "category" to group.category.name,
                "hashtags" to group.hashtags,
                "updatedAtMillis" to group.updatedAtMillis
            )
            col.document(group.id).set(payload).await()
        }
    }

    override suspend fun deleteHashtagGroup(groupId: String): Boolean {
        val col = userCollection("hashtag_groups") ?: return false
        return runFirestoreWrite("deleteHashtagGroup($groupId)") { col.document(groupId).delete().await() }
    }

    override suspend fun syncNote(note: CreatorNote): Boolean {
        val col = userCollection("notes") ?: return false
        return runFirestoreWrite("syncNote(${note.id})") {
            val payload = mapOf(
                "id" to note.id,
                "title" to note.title,
                "content" to note.content,
                "type" to note.type.name,
                "platform" to note.platform.name,
                "isPinned" to note.isPinned,
                "linkedScriptId" to note.linkedScriptId,
                "createdAtMillis" to note.createdAtMillis,
                "updatedAtMillis" to note.updatedAtMillis
            )
            col.document(note.id).set(payload).await()
        }
    }

    override suspend fun deleteNote(noteId: String): Boolean {
        val col = userCollection("notes") ?: return false
        return runFirestoreWrite("deleteNote($noteId)") { col.document(noteId).delete().await() }
    }

    override suspend fun syncLink(link: CreatorLink): Boolean {
        val col = userCollection("links") ?: return false
        return runFirestoreWrite("syncLink(${link.id})") {
            val payload = mapOf(
                "id" to link.id,
                "title" to link.title,
                "url" to link.url,
                "note" to link.note,
                "category" to link.category.name,
                "isFavorite" to link.isFavorite,
                "updatedAtMillis" to link.updatedAtMillis
            )
            col.document(link.id).set(payload).await()
        }
    }

    override suspend fun deleteLink(linkId: String): Boolean {
        val col = userCollection("links") ?: return false
        return runFirestoreWrite("deleteLink($linkId)") { col.document(linkId).delete().await() }
    }

    override suspend fun fetchAllFromCloud(): CloudSyncBundle? {
        if (!isCloudConfigured()) return null
        _syncStatus.value = _syncStatus.value.copy(isSyncing = true)
        return try {
            val (scriptsSnap, captionsSnap, tagsSnap, notesSnap, linksSnap) = withTimeout(15_000L) {
                listOf(
                    userCollection("scripts")?.get()?.await(),
                    userCollection("captions")?.get()?.await(),
                    userCollection("hashtag_groups")?.get()?.await(),
                    userCollection("notes")?.get()?.await(),
                    userCollection("links")?.get()?.await()
                )
            }

            val scripts = scriptsSnap?.documents.orEmpty().mapNotNull { doc ->
                val id = doc.getString("id") ?: doc.id
                Script(
                    id = id,
                    title = doc.getString("title").orEmpty(),
                    description = doc.getString("description").orEmpty(),
                    body = doc.getString("body").orEmpty(),
                    status = ScriptStatus.fromName(doc.getString("status").orEmpty()),
                    platform = PlatformType.fromName(doc.getString("platform").orEmpty()),
                    category = ScriptCategory.fromName(doc.getString("category").orEmpty()),
                    editorName = doc.getString("editorName").orEmpty(),
                    publishingDateMillis = doc.getLong("publishingDateMillis"),
                    reminderEnabled = doc.getBoolean("reminderEnabled") ?: false,
                    isFavorite = doc.getBoolean("isFavorite") ?: false,
                    isPinned = doc.getBoolean("isPinned") ?: false,
                    instagramCaption = doc.getString("instagramCaption").orEmpty(),
                    youtubeDescription = doc.getString("youtubeDescription").orEmpty(),
                    hashtags = doc.getString("hashtags").orEmpty(),
                    links = doc.getString("links").orEmpty(),
                    voiceOverNotes = doc.getString("voiceOverNotes").orEmpty(),
                    thumbnailIdea = doc.getString("thumbnailIdea").orEmpty(),
                    createdAtMillis = doc.getLong("createdAtMillis") ?: 0L,
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L,
                    syncedAtMillis = System.currentTimeMillis(),
                    sentAtMillis = doc.getLong("sentAtMillis"),
                    reminderSentAtMillis = doc.getLong("reminderSentAtMillis")
                )
            }

            val captions = captionsSnap?.documents.orEmpty().map { doc ->
                CaptionTemplate(
                    id = doc.getString("id") ?: doc.id,
                    title = doc.getString("title").orEmpty(),
                    platform = PlatformType.fromName(doc.getString("platform").orEmpty()),
                    content = doc.getString("content").orEmpty(),
                    isFavorite = doc.getBoolean("isFavorite") ?: false,
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L
                )
            }

            val groups = tagsSnap?.documents.orEmpty().map { doc ->
                HashtagGroup(
                    id = doc.getString("id") ?: doc.id,
                    name = doc.getString("name").orEmpty(),
                    category = ScriptCategory.fromName(doc.getString("category").orEmpty()),
                    hashtags = doc.getString("hashtags").orEmpty(),
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L
                )
            }

            val notes = notesSnap?.documents.orEmpty().map { doc ->
                CreatorNote(
                    id = doc.getString("id") ?: doc.id,
                    title = doc.getString("title").orEmpty(),
                    content = doc.getString("content").orEmpty(),
                    type = NoteType.fromName(doc.getString("type").orEmpty()),
                    platform = PlatformType.fromName(doc.getString("platform").orEmpty()),
                    isPinned = doc.getBoolean("isPinned") ?: false,
                    linkedScriptId = doc.getString("linkedScriptId"),
                    createdAtMillis = doc.getLong("createdAtMillis") ?: 0L,
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L
                )
            }

            val links = linksSnap?.documents.orEmpty().map { doc ->
                CreatorLink(
                    id = doc.getString("id") ?: doc.id,
                    title = doc.getString("title").orEmpty(),
                    url = doc.getString("url").orEmpty(),
                    note = doc.getString("note").orEmpty(),
                    category = LinkCategory.fromName(doc.getString("category").orEmpty()),
                    isFavorite = doc.getBoolean("isFavorite") ?: false,
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L
                )
            }

            lastErrorMessage = null
            _syncStatus.value = CloudSyncStatus(
                isSyncing = false,
                lastError = null,
                lastSyncedAtMillis = System.currentTimeMillis()
            )
            CloudSyncBundle(
                scripts = scripts,
                captions = captions,
                hashtagGroups = groups,
                notes = notes,
                links = links
            )
        } catch (err: CancellationException) {
            if (err is TimeoutCancellationException) {
                val formatted = formatFirestoreError(err)
                Log.e("ContentFlowSync", "fetchAllFromCloud timeout: $formatted", err)
                lastErrorMessage = formatted
                _syncStatus.value = _syncStatus.value.copy(isSyncing = false, lastError = formatted)
                return null
            }
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false)
            throw err
        } catch (err: Throwable) {
            val formatted = formatFirestoreError(err)
            Log.e("ContentFlowSync", "fetchAllFromCloud failed: $formatted", err)
            lastErrorMessage = formatted
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false, lastError = formatted)
            null
        }
    }

    override suspend fun deleteAllUserData(): Boolean {
        val uid = currentUid() ?: return false
        return runFirestoreWrite("deleteAllUserData($uid)") {
            val db = FirebaseFirestore.getInstance()
            val userDoc = db.collection("users").document(uid)
            val refs = buildList {
                listOf("scripts", "captions", "hashtag_groups", "notes", "links").forEach { name ->
                    val docs = userDoc.collection(name).get().await().documents
                    docs.forEach { add(it.reference) }
                }
                add(userDoc)
            }
            refs.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }
        }
    }
}

object AudioPermissionBridge {
    private var activityRef: WeakReference<Activity>? = null
    private var requestLauncher: (() -> Unit)? = null
    private var pendingCallback: ((Boolean) -> Unit)? = null

    fun attach(activity: Activity, launcher: () -> Unit) {
        activityRef = WeakReference(activity)
        requestLauncher = launcher
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
            requestLauncher = null
            pendingCallback = null
        }
    }

    fun currentActivity(): Activity? = activityRef?.get()

    fun requestAudioPermission(onResult: (Boolean) -> Unit) {
        val launcher = requestLauncher
        if (launcher == null) {
            onResult(false)
            return
        }
        pendingCallback = onResult
        launcher()
    }

    fun onPermissionResult(granted: Boolean) {
        val cb = pendingCallback
        pendingCallback = null
        cb?.invoke(granted)
    }
}

object VoiceDialogBridge {
    private var activityRef: WeakReference<Activity>? = null
    private var launcher: ((Intent) -> Unit)? = null
    private var pendingCallback: ((String?) -> Unit)? = null

    fun attach(activity: Activity, launch: (Intent) -> Unit) {
        activityRef = WeakReference(activity)
        launcher = launch
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
            launcher = null
            pendingCallback = null
        }
    }

    fun isAvailable(): Boolean = launcher != null

    fun launch(intent: Intent, onResult: (String?) -> Unit): Boolean {
        val activeLauncher = launcher ?: return false
        pendingCallback = onResult
        return runCatching {
            activeLauncher(intent)
            true
        }.getOrElse {
            pendingCallback = null
            false
        }
    }

    fun onActivityResult(resultCode: Int, data: Intent?) {
        val cb = pendingCallback
        pendingCallback = null
        if (resultCode == Activity.RESULT_OK) {
            val spoken = data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            cb?.invoke(spoken)
        } else {
            cb?.invoke(null)
        }
    }
}

class AndroidVoiceInputHelper(
    private val context: Context
) : VoiceInputHelper {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(
        VoiceInputState(isSupported = isAvailable())
    )
    override val state: StateFlow<VoiceInputState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var manualStop = false
    private var stopTimeoutRunnable: Runnable? = null
    private var activeCallback: ((String) -> Unit)? = null

    private fun hasDirectRecognitionService(): Boolean {
        return runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    }

    private fun hasSpeechDialogActivity(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return runCatching {
            context.packageManager.resolveActivity(intent, 0) != null
        }.getOrDefault(false)
    }

    override fun isAvailable(): Boolean {
        return hasDirectRecognitionService() || hasSpeechDialogActivity()
    }

    override fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    override fun startListening(languageTag: String, onFinalText: (String) -> Unit) {
        if (!isAvailable()) {
            _state.value = _state.value.copy(
                isSupported = false,
                isListening = false,
                errorMessage = "Speech recognition service is not available on this device."
            )
            return
        }

        _state.value = _state.value.copy(errorMessage = null)

        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            mainHandler.post {
                AudioPermissionBridge.requestAudioPermission { allowed ->
                    if (allowed) {
                        beginRecognizerOnMain(languageTag, onFinalText)
                    } else {
                        _state.value = _state.value.copy(
                            isListening = false,
                            errorMessage = "Microphone permission is required for voice typing."
                        )
                    }
                }
            }
            return
        }

        beginRecognizerOnMain(languageTag, onFinalText)
    }

    private fun buildRecognizeIntent(languageTag: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
    }

    private fun launchVoiceDialogFallback(languageTag: String, onFinalText: (String) -> Unit): Boolean {
        if (!hasSpeechDialogActivity() || !VoiceDialogBridge.isAvailable()) {
            return false
        }
        val dialogIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...")
        }
        _state.value = _state.value.copy(
            isSupported = true,
            isListening = true,
            partialText = "",
            errorMessage = null
        )
        val launched = VoiceDialogBridge.launch(dialogIntent) { spoken ->
            _state.value = _state.value.copy(isListening = false, partialText = "")
            val clean = spoken?.trim().orEmpty()
            if (clean.isNotBlank()) {
                onFinalText(clean)
            }
        }
        if (!launched) {
            _state.value = _state.value.copy(isListening = false, partialText = "")
        }
        return launched
    }

    private fun beginRecognizerOnMain(languageTag: String, onFinalText: (String) -> Unit) {
        mainHandler.post {
            manualStop = false
            cancelStopTimeout()
            destroyRecognizer()

            if (!hasDirectRecognitionService()) {
                if (!launchVoiceDialogFallback(languageTag, onFinalText)) {
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorMessage = "Enable Google Voice Typing in device settings to use Mic."
                    )
                }
                return@post
            }

            // Use applicationContext (never Activity) so a singleton helper cannot leak an Activity.
            val appContext = context.applicationContext ?: context
            val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }.getOrNull()
            if (recognizer == null) {
                if (!launchVoiceDialogFallback(languageTag, onFinalText)) {
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorMessage = "Unable to start microphone recognizer."
                    )
                }
                return@post
            }
            speechRecognizer = recognizer
            activeCallback = onFinalText
            var receivedSpeech = false
            _state.value = _state.value.copy(
                isSupported = true,
                isListening = true,
                partialText = "",
                errorMessage = null
            )

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(isListening = true, errorMessage = null)
                }

                override fun onBeginningOfSpeech() {
                    receivedSpeech = true
                }

                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        receivedSpeech = true
                        _state.value = _state.value.copy(partialText = partial)
                    }
                }

                override fun onResults(results: Bundle?) {
                    cancelStopTimeout()
                    val callback = activeCallback
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    val fallbackPartial = _state.value.partialText.trim()
                    val finalText = spoken.ifBlank { fallbackPartial }
                    _state.value = _state.value.copy(isListening = false, partialText = "")
                    destroyRecognizer()
                    if (finalText.isNotBlank()) {
                        callback?.invoke(finalText)
                    }
                }

                override fun onError(error: Int) {
                    cancelStopTimeout()
                    val callback = activeCallback
                    val wasManual = manualStop
                    manualStop = false
                    val partial = _state.value.partialText.trim()
                    _state.value = _state.value.copy(isListening = false, partialText = "")
                    destroyRecognizer()
                    if (wasManual) {
                        if (partial.isNotBlank()) callback?.invoke(partial)
                        return
                    }
                    if (!receivedSpeech && (
                            error == SpeechRecognizer.ERROR_CLIENT ||
                                error == SpeechRecognizer.ERROR_SERVER ||
                                error == SpeechRecognizer.ERROR_AUDIO ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                                error == SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT ||
                                error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED
                            )
                    ) {
                        if (callback != null && launchVoiceDialogFallback(languageTag, callback)) {
                            return
                        }
                    }
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that — tap Mic and speak again."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Allow Microphone permission for voice typing."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice typing — check internet & try again."
                        else -> "Voice typing stopped — tap Mic to try again."
                    }
                    _state.value = _state.value.copy(errorMessage = msg)
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = buildRecognizeIntent(languageTag)
            runCatching {
                recognizer.startListening(intent)
            }.onFailure {
                destroyRecognizer()
                if (!launchVoiceDialogFallback(languageTag, onFinalText)) {
                    _state.value = _state.value.copy(
                        isListening = false,
                        partialText = "",
                        errorMessage = "Could not open voice recognizer."
                    )
                }
            }
        }
    }

    override fun stopListening() {
        mainHandler.post {
            manualStop = true
            runCatching { speechRecognizer?.stopListening() }
            if (speechRecognizer == null) {
                _state.value = _state.value.copy(isListening = false, partialText = "")
            } else {
                cancelStopTimeout()
                val runnable = Runnable {
                    if (_state.value.isListening) {
                        _state.value = _state.value.copy(isListening = false, partialText = "")
                        destroyRecognizer()
                    }
                }
                stopTimeoutRunnable = runnable
                mainHandler.postDelayed(runnable, 800L)
            }
        }
    }

    private fun cancelStopTimeout() {
        stopTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        stopTimeoutRunnable = null
    }

    private fun destroyRecognizer() {
        cancelStopTimeout()
        activeCallback = null
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }
}

private val Context.prompterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contentflow_prompter_store"
)

class AndroidPrompterSettingsStore(
    private val context: Context
) : PrompterSettingsStore {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val settingsKey = stringPreferencesKey("prompter_settings_json")

    override val settings: Flow<PrompterSettings> =
        context.prompterDataStore.data.map { prefs ->
            val raw = prefs[settingsKey] ?: return@map PrompterSettings()
            runCatching { json.decodeFromString<PrompterSettings>(raw) }
                .getOrDefault(PrompterSettings())
        }

    override suspend fun updateSettings(transform: (PrompterSettings) -> PrompterSettings) {
        context.prompterDataStore.edit { prefs ->
            val current = prefs[settingsKey]
                ?.let { runCatching { json.decodeFromString<PrompterSettings>(it) }.getOrNull() }
                ?: PrompterSettings()
            val updated = transform(current)
            prefs[settingsKey] = json.encodeToString(updated)
        }
    }
}
