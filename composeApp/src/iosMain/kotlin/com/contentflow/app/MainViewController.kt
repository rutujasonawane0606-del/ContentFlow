package com.contentflow.app

import androidx.compose.ui.window.ComposeUIViewController
import com.contentflow.app.di.commonModule
import com.contentflow.app.di.platformModule
import org.koin.core.context.startKoin

fun initKoinIos() {
    startKoin {
        modules(platformModule, commonModule)
    }
}

fun MainViewController() = ComposeUIViewController {
    ContentFlowApp()
}
