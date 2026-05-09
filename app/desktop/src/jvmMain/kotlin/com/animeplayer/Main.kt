package com.animeplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.animeplayer.platform.PlatformWindow
import com.animeplayer.platform.window.HandleWindowsWindowProc
import com.animeplayer.platform.window.rememberLayoutHitTestOwner
import com.animeplayer.ui.foundation.Platform
import com.animeplayer.ui.foundation.currentPlatform
import com.animeplayer.ui.foundation.layout.LocalPlatformWindow
import com.animeplayer.window.WindowFrame
import java.awt.Dimension

fun main() = application {
    val windowState = rememberWindowState()

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "AnimePlayer",
    ) {
        window.minimumSize = Dimension(800, 600)

        SideEffect {
            window.background = java.awt.Color.BLACK
        }

        val platform = currentPlatform()
        val layoutHitTestOwner = if (platform is Platform.Windows) {
            rememberLayoutHitTestOwner()
        } else {
            null
        }

        CompositionLocalProvider(
            LocalPlatformWindow provides remember(window.windowHandle, this, windowState, platform, layoutHitTestOwner) {
                PlatformWindow(
                    windowHandle = window.windowHandle,
                    windowScope = this,
                    windowState = windowState,
                    platform = platform,
                    layoutHitTestOwner = layoutHitTestOwner,
                )
            },
        ) {
            HandleWindowsWindowProc()

            WindowFrame(
                windowState = windowState,
                onCloseRequest = ::exitApplication,
            ) {
                MainWindowContent()
            }
        }
    }
}

@Composable
private fun FrameWindowScope.MainWindowContent() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        App()
    }
}
