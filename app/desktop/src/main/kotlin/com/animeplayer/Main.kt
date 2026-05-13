package com.animeplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.animeplayer.cef.DesktopWebViewVideoExtractorFactory
import com.animeplayer.videosource.engine.WebMediaSourceManager
import com.animeplayer.platform.PlatformWindow
import com.animeplayer.platform.window.HandleWindowsWindowProc
import com.animeplayer.platform.window.rememberLayoutHitTestOwner
import com.animeplayer.ui.foundation.Platform
import com.animeplayer.ui.foundation.currentPlatform
import com.animeplayer.ui.foundation.layout.LocalPlatformWindow
import com.animeplayer.utils.logging.Logger
import com.animeplayer.window.WindowFrame
import com.animeplayer.window.WindowStateRepository
import java.awt.Dimension
import java.io.File

fun main() = application {
    // 初始化 CEF WebView 视频提取器
    val cacheDir = File(System.getProperty("java.io.tmpdir"), "animeplayer-jcef")
    cacheDir.mkdirs()
    Logger.debug("Main", "启动 JDK: ${System.getProperty("java.home")}, vendor=${System.getProperty("java.vm.vendor")}")
    WebMediaSourceManager.webViewVideoExtractorFactory = DesktopWebViewVideoExtractorFactory(cacheDir)

    val windowStateRepository = remember { WindowStateRepository() }
    val savedState = remember { windowStateRepository.load() }

    val defaultSize = DpSize(1280.dp, 800.dp)

    // 计算初始窗口状态
    val initialWindowState = rememberWindowState(
        size = if (savedState != null && !savedState.hasUnspecified()) {
            val savedSize = windowStateRepository.getSize(savedState)
            val savedPosition = WindowPosition(
                x = windowStateRepository.getPosition(savedState).first,
                y = windowStateRepository.getPosition(savedState).second,
            )
            if (windowStateRepository.isWindowStateValid(savedSize, savedPosition)) {
                savedSize
            } else {
                defaultSize
            }
        } else {
            defaultSize
        },
        position = if (savedState != null && !savedState.hasUnspecified()) {
            val savedSize = windowStateRepository.getSize(savedState)
            val savedPosition = WindowPosition(
                x = windowStateRepository.getPosition(savedState).first,
                y = windowStateRepository.getPosition(savedState).second,
            )
            if (windowStateRepository.isWindowStateValid(savedSize, savedPosition)) {
                savedPosition
            } else {
                WindowPosition.Aligned(Alignment.Center)
            }
        } else {
            WindowPosition.Aligned(Alignment.Center)
        }
    )

    // 保存窗口状态的函数
    val saveWindowState = {
        val currentSize = initialWindowState.size
        val currentPosition = initialWindowState.position
        
        val newState = windowStateRepository.fromDpSize(
            x = currentPosition.x,
            y = currentPosition.y,
            size = currentSize,
        )
        
        if (windowStateRepository.isWindowStateValid(
                windowSize = currentSize,
                windowPosition = currentPosition,
            )
        ) {
            windowStateRepository.save(newState)
        }
    }

    Window(
        onCloseRequest = {
            saveWindowState()
            DesktopWebViewVideoExtractorFactory.dispose()
            exitApplication()
        },
        state = initialWindowState,
        title = "AnimePlayer",
    ) {
        DisposableEffect(Unit) {
            onDispose { DesktopWebViewVideoExtractorFactory.dispose() }
        }

        window.minimumSize = Dimension(320, 480)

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
            LocalPlatformWindow provides remember(window.windowHandle, this, initialWindowState, platform, layoutHitTestOwner) {
                PlatformWindow(
                    windowHandle = window.windowHandle,
                    windowScope = this,
                    windowState = initialWindowState,
                    platform = platform,
                    layoutHitTestOwner = layoutHitTestOwner,
                )
            },
        ) {
            HandleWindowsWindowProc()

            WindowFrame(
                windowState = initialWindowState,
                onCloseRequest = {
                    saveWindowState()
                    exitApplication()
                },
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
