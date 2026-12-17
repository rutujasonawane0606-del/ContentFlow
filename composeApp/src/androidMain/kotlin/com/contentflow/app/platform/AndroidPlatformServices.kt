package com.contentflow.app.platform

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.app.NotificationCompat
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
import com.contentflow.app.domain.model.CreatorNote
import com.contentflow.app.domain.model.HashtagGroup
import com.contentflow.app.domain.model.NoteType
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptCategory
import com.contentflow.app.domain.model.ScriptStatus
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.util.concurrent.TimeUnit

object ReminderNotificationChannel {
    const val CHANNEL_ID = "contentflow_reminders"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Content Publishing Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Alerts for scheduled Instagram & YouTube content"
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
        context.startActivity(chooser)
    }

    override fun shareScriptPdf(script: Script) {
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
        drawSection("INSTAGRAM CAPTION", script.instagramCaption)
        drawSection("YOUTUBE DESCRIPTION", script.youtubeDescription)
        drawSection("HASHTAGS", script.hashtags)

        document.finishPage(page)

        val dir = File(context.cacheDir, "shared_scripts").apply { mkdirs() }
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

class AndroidReminderScheduler(
    private val context: Context
) : ReminderScheduler {
    override fun scheduleReminder(
        scriptId: String,
        title: String,
        platformLabel: String,
        triggerAtMillis: Long
    ) {
        val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(5_000L)
        val inputData = Data.Builder()
            .putString(ContentReminderWorker.KEY_SCRIPT_ID, scriptId)
            .putString(ContentReminderWorker.KEY_TITLE, title)
            .putString(ContentReminderWorker.KEY_PLATFORM, platformLabel)
            .build()

        val request = OneTimeWorkRequestBuilder<ContentReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(scriptId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancelReminder(scriptId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(scriptId))
    }

    private fun uniqueWorkName(scriptId: String) = "script_reminder_$scriptId"
}

class ContentReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        ReminderNotificationChannel.ensureCreated(applicationContext)
        val scriptId = inputData.getString(KEY_SCRIPT_ID) ?: "reminder"
        val title = inputData.getString(KEY_TITLE) ?: "Scheduled Content"
        val platform = inputData.getString(KEY_PLATFORM) ?: "ContentFlow"

        val launchIntent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
        val pendingIntent = launchIntent?.let {
            android.app.PendingIntent.getActivity(
                applicationContext,
                scriptId.hashCode(),
                it,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(applicationContext, ReminderNotificationChannel.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Publishing Reminder ($platform)")
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(scriptId.hashCode(), notification)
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

    override suspend fun syncScript(script: Script): Boolean {
        val col = userCollection("scripts") ?: return false
        return runCatching {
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
                "instagramCaption" to script.instagramCaption,
                "youtubeDescription" to script.youtubeDescription,
                "hashtags" to script.hashtags,
                "voiceOverNotes" to script.voiceOverNotes,
                "thumbnailIdea" to script.thumbnailIdea,
                "createdAtMillis" to script.createdAtMillis,
                "updatedAtMillis" to script.updatedAtMillis
            )
            col.document(script.id).set(payload).await()
            true
        }.getOrDefault(false)
    }

    override suspend fun deleteScript(scriptId: String): Boolean {
        val col = userCollection("scripts") ?: return false
        return runCatching {
            col.document(scriptId).delete().await()
            true
        }.getOrDefault(false)
    }

    override suspend fun syncCaption(caption: CaptionTemplate): Boolean {
        val col = userCollection("captions") ?: return false
        return runCatching {
            val payload = mapOf(
                "id" to caption.id,
                "title" to caption.title,
                "platform" to caption.platform.name,
                "content" to caption.content,
                "isFavorite" to caption.isFavorite,
                "updatedAtMillis" to caption.updatedAtMillis
            )
            col.document(caption.id).set(payload).await()
            true
        }.getOrDefault(false)
    }

    override suspend fun syncHashtagGroup(group: HashtagGroup): Boolean {
        val col = userCollection("hashtag_groups") ?: return false
        return runCatching {
            val payload = mapOf(
                "id" to group.id,
                "name" to group.name,
                "category" to group.category.name,
                "hashtags" to group.hashtags,
                "updatedAtMillis" to group.updatedAtMillis
            )
            col.document(group.id).set(payload).await()
            true
        }.getOrDefault(false)
    }

    override suspend fun syncNote(note: CreatorNote): Boolean {
        val col = userCollection("notes") ?: return false
        return runCatching {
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
            true
        }.getOrDefault(false)
    }

    override suspend fun fetchAllFromCloud(): CloudSyncBundle? {
        if (!isCloudConfigured()) return null
        return runCatching {
            val scriptsSnap = userCollection("scripts")?.get()?.await()
            val captionsSnap = userCollection("captions")?.get()?.await()
            val tagsSnap = userCollection("hashtag_groups")?.get()?.await()
            val notesSnap = userCollection("notes")?.get()?.await()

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
                    instagramCaption = doc.getString("instagramCaption").orEmpty(),
                    youtubeDescription = doc.getString("youtubeDescription").orEmpty(),
                    hashtags = doc.getString("hashtags").orEmpty(),
                    voiceOverNotes = doc.getString("voiceOverNotes").orEmpty(),
                    thumbnailIdea = doc.getString("thumbnailIdea").orEmpty(),
                    createdAtMillis = doc.getLong("createdAtMillis") ?: 0L,
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L,
                    syncedAtMillis = System.currentTimeMillis()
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

            CloudSyncBundle(
                scripts = scripts,
                captions = captions,
                hashtagGroups = groups,
                notes = notes
            )
        }.getOrNull()
    }
}
