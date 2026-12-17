package com.contentflow.app

import androidx.compose.runtime.Composable
import com.contentflow.app.navigation.ContentFlowNavHost
import com.contentflow.app.ui.theme.ContentFlowTheme

@Composable
fun ContentFlowApp() {
    ContentFlowTheme {
        ContentFlowNavHost()
    }
}
