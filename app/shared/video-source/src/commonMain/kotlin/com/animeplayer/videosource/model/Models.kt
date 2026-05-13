package com.animeplayer.videosource.model

/**
 * 搜索结果项
 */
data class SearchResult(
    val title: String,
    val url: String,
    val coverUrl: String? = null
)

/**
 * 剧集信息
 */
data class EpisodeInfo(
    val title: String,
    val url: String,
    val episodeSort: Int? = null
)

/**
 * 播放信息
 */
data class PlayInfo(
    val videoUrl: String,
    val referer: String? = null,
    val headers: Map<String, String> = emptyMap()
)
