package com.animeplayer.platform

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import com.animeplayer.platform.window.BasicWindowProc
import com.animeplayer.platform.window.LayoutHitTestOwner
import com.animeplayer.ui.foundation.Platform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

actual open class PlatformWindow(
    val windowHandle: Long,
    val windowScope: WindowScope? = null,
    val windowState: WindowState,
    val platform: Platform,
    val layoutHitTestOwner: LayoutHitTestOwner? = null
) {
    internal var savedWindowsWindowState: SavedWindowsWindowState? = null

    internal val windowsWindowProc = MutableStateFlow<BasicWindowProc?>(null)

    // Common desktop accent color for window
    val accentColor: Flow<Color>
        get() = windowsWindowProc.flatMapLatest {
            it?.accentColor ?: flowOf(Color.Unspecified)
        }

    private var isWindowsUndecoratedFullscreen by mutableStateOf(false)

    actual val isExactlyMaximized: Boolean get() = windowState.placement == WindowPlacement.Maximized

    actual val isUndecoratedFullscreen: Boolean by derivedStateOf {
        if (platform is Platform.Windows) {
            isWindowsUndecoratedFullscreen
        } else {
            windowState.placement == WindowPlacement.Fullscreen
        }
    }

    actual val deviceOrientation: DeviceOrientation = DeviceOrientation.LANDSCAPE

    internal fun onWindowsUndecoratedFullscreenStateChange(newState: Boolean) {
        isWindowsUndecoratedFullscreen = newState
    }

    actual fun maximize() {
        windowState.placement = WindowPlacement.Maximized
    }

    actual fun floating() {
        windowState.placement = WindowPlacement.Floating
    }
}

class SavedWindowsWindowState(
    val style: Int,
    val exStyle: Int,
    val rect: Rect,
    val maximized: Boolean,
)
