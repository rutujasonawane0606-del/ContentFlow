package com.contentflow.app.ui.studio

import androidx.compose.runtime.Composable
import com.contentflow.app.ui.captions.CaptionHashtagScreen

@Composable
fun StudioVaultScreen(
    initialTab: Int = 0,
    onOpenScript: (String) -> Unit
) {
    // Unified Creator Studio bank: Captions & Posts | Product/Outfit Links | Hashtag Groups
    CaptionHashtagScreen()
}
