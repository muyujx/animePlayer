package com.animeplayer.ui.player

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 全屏管理器接口
 * 用于控制播放器全屏状态（隐藏/显示系统栏）
 */
interface FullscreenManager {
    /** 进入全屏（隐藏系统栏） */
    fun enterFullscreen()
    /** 退出全屏（显示系统栏） */
    fun exitFullscreen()
    /** 当前是否全屏 */
    val isFullscreen: Boolean
}

/**
 * 空实现（Desktop 或不支持全屏的平台）
 */
class NoopFullscreenManager : FullscreenManager {
    override fun enterFullscreen() {}
    override fun exitFullscreen() {}
    override val isFullscreen: Boolean = false
}

/** CompositionLocal 用于在 Compose 树中提供 FullscreenManager */
val LocalFullscreenManager = staticCompositionLocalOf<FullscreenManager> { NoopFullscreenManager() }
