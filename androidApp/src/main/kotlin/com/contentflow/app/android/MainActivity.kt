package com.contentflow.app.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.contentflow.app.ContentFlowApp
import com.contentflow.app.platform.AudioPermissionBridge
import com.contentflow.app.platform.GoogleSignInBridge
import com.contentflow.app.platform.ReminderDeepLinkBus
import com.contentflow.app.platform.VoiceDialogBridge

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully */ }

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        AudioPermissionBridge.onPermissionResult(granted)
    }

    private val speechDialogLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        VoiceDialogBridge.onActivityResult(result.resultCode, result.data)
    }

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        GoogleSignInBridge.onActivityResult(result.resultCode, result.data)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GoogleSignInBridge.attach(this) { intent ->
            googleSignInLauncher.launch(intent)
        }
        AudioPermissionBridge.attach(this) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        VoiceDialogBridge.attach(this) { intent ->
            speechDialogLauncher.launch(intent)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        requestNotificationPermissionIfNeeded()
        handleReminderIntent(intent)
        setContent {
            ContentFlowApp(
                onDarkModeChanged = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = style,
                        navigationBarStyle = style
                    )
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleReminderIntent(intent)
    }

    private fun handleReminderIntent(intent: Intent?) {
        val scriptId = intent?.getStringExtra(ReminderDeepLinkBus.EXTRA_SCRIPT_ID)
        ReminderDeepLinkBus.emit(scriptId)
    }

    override fun onDestroy() {
        GoogleSignInBridge.detach(this)
        AudioPermissionBridge.detach(this)
        VoiceDialogBridge.detach(this)
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
