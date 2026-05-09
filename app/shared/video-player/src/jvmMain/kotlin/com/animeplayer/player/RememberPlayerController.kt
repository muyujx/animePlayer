package com.animeplayer.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberPlayerController(): PlayerController {
    return remember { VlcPlayerController() }
}