package com.animeplayer.source

/**
 * 视频源类型
 */
sealed class VideoSource {
    /**
     * HTTP视频源，直接播放URL
     */
    data class Http(val url: String) : VideoSource()

    /**
     * 本地视频源
     */
    data class Local(val uri: String) : VideoSource()

    /**
     * Bangumi视频源，需要通过海星动漫获取播放地址
     * @param animeId Bangumi动漫ID
     * @param episodeId Bangumi剧集ID
     * @param animeName 动漫名称（用于搜索）
     * @param episodeSort 剧集序号（用于匹配）
     */
    data class Bangumi(
        val animeId: String,
        val episodeId: String,
        val animeName: String? = null,
        val episodeSort: Int? = null
    ) : VideoSource()

    /**
     * 海星动漫视频源
     * @param animeId 海星动漫的动漫ID
     * @param sourceIndex 播放源索引（0-5）
     * @param episodeIndex 集数索引（0-based）
     */
    data class HaiXing(
        val animeId: String,
        val sourceIndex: Int = 0,
        val episodeIndex: Int
    ) : VideoSource()
}