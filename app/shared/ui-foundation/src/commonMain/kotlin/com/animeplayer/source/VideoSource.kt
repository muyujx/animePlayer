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
     * Bangumi视频源，需要通过网页数据源获取播放地址
     * @param animeId Bangumi动漫ID
     * @param episodeId Bangumi剧集ID
     * @param animeName 动漫名称（用于搜索）
     * @param episodeSort 剧集序号（用于匹配）
     * @param sourceName 数据源名称（可选，默认使用风铃动漫）
     */
    data class Bangumi(
        val animeId: String,
        val episodeId: String,
        val animeName: String? = null,
        val episodeSort: Int? = null,
        val sourceName: String? = null
    ) : VideoSource()

    /**
     * 网页视频源，通过CSS选择器从网页提取视频地址
     * @param animeName 动漫名称（用于搜索）
     * @param episodeSort 剧集序号（用于匹配）
     * @param sourceName 数据源名称（可选，默认使用风铃动漫）
     */
    data class Web(
        val animeName: String,
        val episodeSort: Int? = null,
        val sourceName: String? = null
    ) : VideoSource()
}