package com.contentflow.app.ui.teleprompter

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.platform.PlatformTeleprompterStudio
import com.contentflow.app.platform.PlatformVideoPreviewScreen
import com.contentflow.app.ui.theme.CreatorColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TeleprompterScreen(
    scriptId: String?,
    onBack: () -> Unit,
    onEditScript: (String) -> Unit,
    onCreateNewScript: () -> Unit,
    onVideoSaved: (videoUriString: String, scriptId: String) -> Unit,
    viewModel: TeleprompterViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(scriptId) {
        viewModel.setInitialScriptId(scriptId)
    }

    if (!state.isLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreatorColors.ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = CreatorColors.CoralAccent)
        }
        return
    }

    val active = state.activeScript
    if (active == null) {
        TeleprompterEmptyScriptsScreen(
            onBack = onBack,
            onCreateNewScript = onCreateNewScript
        )
        return
    }

    PlatformTeleprompterStudio(
        scripts = state.scripts,
        activeScript = active,
        settings = state.settings,
        onSelectScript = viewModel::selectScript,
        onUpdateSettings = viewModel::updateSettings,
        onBack = onBack,
        onEditScript = onEditScript,
        onCreateNewScript = onCreateNewScript,
        onVideoSaved = { uriString, sid ->
            viewModel.saveRecordedVideo(sid, uriString)
            onVideoSaved(uriString, sid)
        }
    )
}

@Composable
fun VideoPreviewScreen(
    videoUriString: String,
    scriptId: String,
    onRecordAgain: () -> Unit,
    onDoneBack: () -> Unit,
    viewModel: TeleprompterViewModel = koinViewModel()
) {
    PlatformVideoPreviewScreen(
        videoUriString = videoUriString,
        scriptId = scriptId,
        onMarkScriptRecorded = { viewModel.saveRecordedVideo(scriptId, videoUriString) },
        onClearRecordedVideo = { viewModel.clearRecordedVideo(scriptId, videoUriString) },
        onRecordAgain = onRecordAgain,
        onDoneBack = onDoneBack
    )
}
