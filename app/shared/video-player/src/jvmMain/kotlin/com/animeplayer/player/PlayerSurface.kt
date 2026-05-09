package com.animeplayer.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import uk.co.caprica.vlcj.player.component.EmbeddedMediaPlayerComponent

@Composable
actual fun PlayerSurface(controller: PlayerController, modifier: Modifier) {
    val vlcController = controller as VlcPlayerController
    SwingPanel(
        factory = { vlcController.surfaceComponent },
        modifier = modifier,
    )
}