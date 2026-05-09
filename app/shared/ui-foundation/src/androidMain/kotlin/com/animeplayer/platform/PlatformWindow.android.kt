package com.animeplayer.platform

/**
 * Android 平台窗口抽象
 */
actual class PlatformWindow {
    actual val isExactlyMaximized: Boolean = false
    actual val isUndecoratedFullscreen: Boolean = false
    actual val deviceOrientation: DeviceOrientation = DeviceOrientation.PORTRAIT

    actual fun maximize() {}
    actual fun floating() {}
}
