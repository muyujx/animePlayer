package com.animeplayer.window

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowState
import com.animeplayer.ui.foundation.Platform
import com.animeplayer.ui.foundation.currentPlatform

/**
 * 窗口框架 - 根据平台选择不同的窗口装饰方案
 * 当前仅支持 Windows 自定义标题栏
 */
@Composable
fun FrameWindowScope.WindowFrame(
    windowState: WindowState,
    onCloseRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    when (currentPlatform()) {
        is Platform.Windows -> {
            WindowsWindowFrame(
                windowState = windowState,
                onCloseRequest = onCloseRequest,
                content = content,
            )
        }
        else -> {
            content()
        }
    }
}
