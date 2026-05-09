package com.animeplayer.ui.foundation.interaction

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animeplayer.ui.foundation.LocalPlatform
import com.animeplayer.ui.foundation.Platform
import com.animeplayer.ui.foundation.layout.LocalPlatformWindow

@Composable
actual inline fun WindowDragArea(
    modifier: Modifier,
    crossinline content: @Composable () -> Unit
) {
    // 在 Windows 上拖拽通过 Win32 hit-test 实现, 不需要 WindowDraggableArea
    if (LocalPlatform.current is Platform.Windows) {
        Box(modifier) {
            content()
        }
    } else {
        val windowScope = LocalPlatformWindow.current.windowScope
        windowScope?.run {
            WindowDraggableArea(modifier) {
                content()
            }
        } ?: content()
    }
}
