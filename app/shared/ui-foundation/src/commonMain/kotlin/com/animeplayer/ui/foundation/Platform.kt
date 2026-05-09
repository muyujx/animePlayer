package com.animeplayer.ui.foundation

/**
 * 平台检测
 */
sealed class Platform {
    data object Windows : Platform()
    data object MacOS : Platform()
    data object Linux : Platform()
    data object Android : Platform()
}

expect fun currentPlatform(): Platform
