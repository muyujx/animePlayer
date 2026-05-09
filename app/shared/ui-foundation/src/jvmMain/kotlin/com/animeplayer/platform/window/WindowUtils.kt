package com.animeplayer.platform.window

import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.WindowState
import com.animeplayer.platform.PlatformWindow
import com.animeplayer.ui.foundation.Platform
import com.animeplayer.ui.foundation.currentPlatform
import org.jetbrains.skiko.SkiaLayer
import java.awt.Container
import java.awt.Cursor
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Toolkit
import java.awt.Window
import java.awt.image.BufferedImage
import javax.swing.JComponent

@RequiresOptIn(
    message = "This is unsafe platform API, use [ComposeWindow.setTitleBar] instead.",
    level = RequiresOptIn.Level.ERROR,
)
annotation class UnsafePlatformWindowApi

/**
 * 窗口工具接口
 */
interface WindowUtils {
    @UnsafePlatformWindowApi
    fun setTitleBarColor(hwnd: Long, color: Color): Boolean = false

    @UnsafePlatformWindowApi
    fun setDarkTitleBar(hwnd: Long, dark: Boolean): Boolean = false

    suspend fun setUndecoratedFullscreen(window: PlatformWindow, windowState: WindowState, undecorated: Boolean) {}

    fun setPreventScreenSaver(prevent: Boolean) {}

    companion object {
        val instance by lazy {
            val platform = currentPlatform()
            when (platform) {
                is Platform.Windows -> WindowsWindowUtils.instance
                else -> object : WindowUtils {}
            }
        }
    }
}

abstract class AwtWindowUtils : WindowUtils {
    companion object {
        val blankCursor: Cursor? by lazy {
            if (GraphicsEnvironment.isHeadless()) return@lazy null
            Toolkit.getDefaultToolkit().createCustomCursor(
                BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), Point(0, 0), "blank cursor",
            )
        }
    }
}

/**
 * 为桌面端窗口设置标题栏颜色
 * - Windows 10 22000+: 设置自定义标题栏颜色
 * - 旧版 Windows: 仅设置暗色/亮色模式
 */
@OptIn(UnsafePlatformWindowApi::class)
fun ComposeWindow.setTitleBar(color: Color, dark: Boolean) {
    val platform = currentPlatform()
    if (platform is Platform.Windows) {
        val winBuild = WindowsWindowUtils.instance.windowsBuildNumber()
        if (winBuild == null) return
        if (winBuild >= 22000) {
            WindowUtils.instance.setTitleBarColor(windowHandle, color)
        } else {
            WindowUtils.instance.setDarkTitleBar(windowHandle, dark)
        }
    }
}

fun Window.findSkiaLayer() = findComponent<SkiaLayer>()

private fun <T : JComponent> findComponent(
    container: Container,
    klass: Class<T>,
): T? {
    val componentSequence = container.components.asSequence()
    return componentSequence
        .filter { klass.isInstance(it) }
        .ifEmpty {
            componentSequence
                .filterIsInstance<Container>()
                .mapNotNull { findComponent(it, klass) }
        }.map { klass.cast(it) }
        .firstOrNull()
}

private inline fun <reified T : JComponent> Container.findComponent() = findComponent(this, T::class.java)
