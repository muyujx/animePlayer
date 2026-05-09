package com.animeplayer.ui.foundation.interaction

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 窗口拖拽区域 - 在 Windows 上通过 Win32 hit-test 实现原生拖拽
 */
@Composable
expect inline fun WindowDragArea(
    modifier: Modifier = Modifier,
    crossinline content: @Composable () -> Unit = {}
)
