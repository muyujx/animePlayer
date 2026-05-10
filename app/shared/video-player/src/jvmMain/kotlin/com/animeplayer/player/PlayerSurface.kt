package com.animeplayer.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import com.animeplayer.utils.logging.Logger
import uk.co.caprica.vlcj.player.component.EmbeddedMediaPlayerComponent

@Composable
actual fun PlayerSurface(controller: PlayerController, modifier: Modifier) {
    Logger.debug("PlayerSurface", "PlayerSurface 开始渲染")
    val vlcController = controller as VlcPlayerController
    Logger.debug("PlayerSurface", "控制器已转换为 VlcPlayerController")
    
    SwingPanel(
        factory = {
            Logger.debug("PlayerSurface", "SwingPanel factory 调用, 创建 surfaceComponent")
            vlcController.surfaceComponent
        },
        modifier = modifier,
    )
    Logger.debug("PlayerSurface", "SwingPanel 渲染完成")
}