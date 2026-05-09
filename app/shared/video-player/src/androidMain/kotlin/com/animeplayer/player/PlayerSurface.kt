package com.animeplayer.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView

@Composable
actual fun PlayerSurface(controller: PlayerController, modifier: Modifier) {
    val exoController = controller as ExoPlayerController
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoController.player
                useController = false
            }
        },
        modifier = modifier,
    )
}