package com.contentflow.app

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.contentflow.app.di.commonModule
import com.contentflow.app.di.platformModule
import org.jetbrains.skia.Image
import org.koin.core.context.startKoin

private fun loadDesktopIcon(): BitmapPainter? {
    return runCatching {
        val stream = Thread.currentThread().contextClassLoader
            ?.getResourceAsStream("contentflow_icon.png") ?: return null
        val bytes = stream.use { it.readBytes() }
        BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap())
    }.getOrNull()
}

fun main() {
    startKoin {
        modules(platformModule, commonModule)
    }

    application {
        val windowIcon = remember { loadDesktopIcon() }
        Window(
            onCloseRequest = ::exitApplication,
            title = "ContentFlow Studio",
            icon = windowIcon,
            state = rememberWindowState(width = 1040.dp, height = 780.dp)
        ) {
            ContentFlowApp()
        }
    }
}
