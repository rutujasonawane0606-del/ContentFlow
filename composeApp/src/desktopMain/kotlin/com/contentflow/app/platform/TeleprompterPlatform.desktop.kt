package com.contentflow.app.platform

import androidx.compose.runtime.Composable
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.Script
import com.contentflow.app.ui.teleprompter.TeleprompterReadingOnlyStudio

@Composable
actual fun PlatformTeleprompterStudio(
    scripts: List<Script>,
    activeScript: Script,
    settings: PrompterSettings,
    onSelectScript: (String) -> Unit,
    onUpdateSettings: ((PrompterSettings) -> PrompterSettings) -> Unit,
    onBack: () -> Unit,
    onEditScript: (String) -> Unit,
    onCreateNewScript: () -> Unit,
    onVideoSaved: (videoUriString: String, scriptId: String) -> Unit
) {
    TeleprompterReadingOnlyStudio(
        scripts = scripts,
        activeScript = activeScript,
        settings = settings,
        onSelectScript = onSelectScript,
        onUpdateSettings = onUpdateSettings,
        onBack = onBack,
        onEditScript = onEditScript,
        onCreateNewScript = onCreateNewScript
    )
}

@Composable
actual fun PlatformVideoPreviewScreen(
    videoUriString: String,
    scriptId: String,
    onMarkScriptRecorded: () -> Unit,
    onClearRecordedVideo: () -> Unit,
    onRecordAgain: () -> Unit,
    onDoneBack: () -> Unit
) {
    onDoneBack()
}
