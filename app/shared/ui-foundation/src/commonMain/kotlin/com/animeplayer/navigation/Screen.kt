package com.animeplayer.navigation

import com.animeplayer.source.VideoSource

/**
 * 应用导航路由定义
 */
sealed class Screen {
    /** 首页 */
    data object Home : Screen()

    /**
     * 动漫详情页
     * @param animeId 动漫ID
     */
    data class Detail(val animeId: String) : Screen()

    /**
     * 播放器页面
     * @param source 视频源
     * @param animeId 关联的动漫ID（用于返回详情页）
     */
    data class Player(
        val source: VideoSource,
        val animeId: String? = null
    ) : Screen()
}