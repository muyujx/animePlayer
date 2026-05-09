package com.animeplayer.platform

/**
 * 公共的 Window 抽象
 */
expect class PlatformWindow {
    val isExactlyMaximized: Boolean
    val isUndecoratedFullscreen: Boolean
    val deviceOrientation: DeviceOrientation

    fun maximize()
    fun floating()
}

enum class DeviceOrientation {
    PORTRAIT,
    LANDSCAPE,
}
