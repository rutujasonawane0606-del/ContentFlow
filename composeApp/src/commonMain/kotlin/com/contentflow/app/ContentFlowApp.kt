package com.contentflow.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.navigation.ContentFlowNavHost
import com.contentflow.app.platform.AuthService
import com.contentflow.app.platform.PrompterSettingsStore
import com.contentflow.app.ui.theme.ContentFlowTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun ContentFlowApp(
    onDarkModeChanged: (Boolean) -> Unit = {}
) {
    val settingsStore: PrompterSettingsStore = koinInject()
    val authService: AuthService = koinInject()
    val repository: CreatorRepository = koinInject()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by settingsStore.settings.collectAsStateWithLifecycle(initialValue = PrompterSettings())
    val currentUser by authService.currentUser.collectAsStateWithLifecycle()

    LaunchedEffect(settings.darkModeEnabled) {
        onDarkModeChanged(settings.darkModeEnabled)
    }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            repository.syncAllWithCloud()
        }
    }

    DisposableEffect(lifecycleOwner, currentUser?.uid) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && currentUser != null) {
                scope.launch {
                    repository.syncPendingScriptsIfNeeded()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    ContentFlowTheme(darkTheme = settings.darkModeEnabled) {
        ContentFlowNavHost()
    }
}
