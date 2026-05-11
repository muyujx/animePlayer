package com.animeplayer

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.animeplayer.ui.player.FullscreenManager

/**
 * Android 平台的全屏管理器实现
 * 通过隐藏系统栏和设置屏幕方向来实现全屏
 */
class AndroidFullscreenManager(
    private val activity: Activity
) : FullscreenManager {
    private var _isFullscreen = false
    
    override val isFullscreen: Boolean get() = _isFullscreen

    override fun enterFullscreen() {
        _isFullscreen = true
        // 保持屏幕常亮
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // 隐藏系统栏
        val windowInsetsController = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        // 设置横屏
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    }

    override fun exitFullscreen() {
        _isFullscreen = false
        // 取消屏幕常亮
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // 显示系统栏
        val windowInsetsController = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
        // 设置竖屏
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}
