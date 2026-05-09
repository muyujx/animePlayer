package com.animeplayer.ui.foundation.interaction

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual inline fun WindowDragArea(
    modifier: Modifier,
    crossinline content: @Composable () -> Unit
) {
    content()
}
