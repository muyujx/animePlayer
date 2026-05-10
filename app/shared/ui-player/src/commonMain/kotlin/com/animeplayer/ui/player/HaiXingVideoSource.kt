package com.animeplayer.ui.player

import com.animeplayer.haixing.HaiXingApiClient
import com.animeplayer.haixing.HaiXingPlayInfo

/**
 * 海星动漫视频源辅助类
 *
 * 提供从Bangumi动漫信息获取海星动漫播放地址的功能。
 * 工作流程：
 * 1. 使用Bangumi动漫名称在海星动漫搜索
 * 2. 找到匹配的动漫后，获取剧集列表
 * 3. 根据剧集序号匹配对应的剧集
 * 4. 获取该剧集的视频播放URL
 */
object HaiXingVideoSource {

    // 海星动漫API客户端（懒加载）
    private val apiClient by lazy { HaiXingApiClient.createDefault() }

    // 搜索结果缓存，避免重复搜索
    private val searchCache = mutableMapOf<String, List<com.animeplayer.haixing.HaiXingAnime>>()

    // 动漫ID到海星动漫ID的映射缓存
    private val animeMapping = mutableMapOf<String, String>()

    /**
     * 从Bangumi动漫信息获取播放地址
     *
     * @param animeId Bangumi动漫ID
     * @param episodeId Bangumi剧集ID
     * @param animeName 动漫名称（用于搜索）
     * @param episodeSort 剧集序号（用于匹配）
     * @return 播放信息，包含视频URL；如果未找到则返回null
     */
    suspend fun getPlayUrlFromBangumi(
        animeId: String,
        episodeId: String,
        animeName: String?,
        episodeSort: Int?
    ): HaiXingPlayInfo? {
        // 如果没有动漫名称，无法搜索
        if (animeName.isNullOrBlank()) {
            return null
        }

        // 搜索海星动漫
        val searchResults = searchAnime(animeName)
        if (searchResults.isEmpty()) {
            return null
        }

        // 取第一个搜索结果（最匹配的）
        val matchedAnime = searchResults.first()
        animeMapping[animeId] = matchedAnime.id

        // 获取剧集列表
        val episodes = apiClient.getEpisodes(matchedAnime.id)
        if (episodes.isEmpty()) {
            return null
        }

        // 根据剧集序号匹配
        val targetEpisodeIndex = if (episodeSort != null && episodeSort > 0) {
            // 剧集序号从1开始，索引从0开始
            (episodeSort - 1).coerceIn(0, episodes.size - 1)
        } else {
            // 默认播放第一集
            0
        }

        // 获取播放地址
        return apiClient.getPlayUrl(
            animeId = matchedAnime.id,
            sourceIndex = 0, // 使用第一个播放源
            episodeIndex = targetEpisodeIndex
        )
    }

    /**
     * 直接从海星动漫获取播放地址
     *
     * @param animeId 海星动漫的动漫ID
     * @param sourceIndex 播放源索引（0-5）
     * @param episodeIndex 集数索引（0-based）
     * @return 播放信息
     */
    suspend fun getPlayUrl(
        animeId: String,
        sourceIndex: Int = 0,
        episodeIndex: Int
    ): HaiXingPlayInfo? {
        return apiClient.getPlayUrl(animeId, sourceIndex, episodeIndex)
    }

    /**
     * 搜索动漫
     *
     * @param keyword 搜索关键词
     * @return 搜索结果列表
     */
    suspend fun searchAnime(keyword: String): List<com.animeplayer.haixing.HaiXingAnime> {
        // 检查缓存
        searchCache[keyword]?.let { return it }

        // 搜索并缓存结果
        val results = apiClient.searchAnime(keyword)
        if (results.isNotEmpty()) {
            searchCache[keyword] = results
        }
        return results
    }

    /**
     * 获取动漫的剧集列表
     *
     * @param animeId 海星动漫的动漫ID
     * @param sourceIndex 播放源索引
     * @return 剧集列表
     */
    suspend fun getEpisodes(animeId: String, sourceIndex: Int = 0): List<com.animeplayer.haixing.HaiXingEpisode> {
        return apiClient.getEpisodes(animeId, sourceIndex)
    }

    /**
     * 清除缓存
     */
    fun clearCache() {
        searchCache.clear()
        animeMapping.clear()
    }
}
