package com.animeplayer.videosource.engine

import com.animeplayer.bangumi.BangumiHttpClient
import com.animeplayer.utils.logging.Logger
import com.animeplayer.videosource.model.EpisodeInfo
import com.animeplayer.videosource.model.PlayInfo
import com.animeplayer.videosource.model.SearchResult
import com.animeplayer.videosource.plugin.Plugin
import com.animeplayer.videosource.plugin.VideoSourceManager
import io.ktor.client.HttpClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 网页视频源管理器
 *
 * 管理当前使用的视频站点插件，提供搜索、剧集列表、播放地址获取的便捷API。
 * 支持多源并发搜索：同时向所有可用插件发起搜索，使用最先返回有效结果的插件。
 */
class WebMediaSourceManager(
    httpClient: HttpClient = BangumiHttpClient.create()
) {
    private var currentPlugin: Plugin? = VideoSourceManager.getDefault()
    private val engine = WebMediaSourceEngine(httpClient, factoryProvider = { webViewVideoExtractorFactory })

    companion object {
        /** 平台相关的 WebView 视频提取器工厂，由平台入口设置 */
        var webViewVideoExtractorFactory: WebViewVideoExtractorFactory? = null
    }

    /**
     * 设置当前使用的插件（按名称）
     */
    fun setCurrentSourceByName(name: String): Boolean {
        val plugin = VideoSourceManager.getByName(name) ?: return false
        currentPlugin = plugin
        return true
    }

    /**
     * 直接设置当前使用的插件
     */
    fun setCurrentPlugin(plugin: Plugin) {
        currentPlugin = plugin
    }

    /**
     * 获取当前使用的插件
     */
    fun getCurrentPlugin(): Plugin? = currentPlugin

    /**
     * 使用当前插件搜索番剧
     */
    suspend fun search(keyword: String): List<SearchResult> {
        val plugin = currentPlugin ?: run {
            VideoSourceManager.getDefault() ?: return emptyList()
        }.also { currentPlugin = it }
        return engine.search(plugin, keyword)
    }

    /**
     * 获取剧集列表
     */
    suspend fun getEpisodes(detailUrl: String): List<EpisodeInfo> {
        val plugin = currentPlugin ?: run {
            VideoSourceManager.getDefault() ?: return emptyList()
        }.also { currentPlugin = it }
        return engine.getEpisodes(plugin, detailUrl)
    }

    /**
     * 获取播放地址
     */
    suspend fun getPlayUrl(playUrl: String): PlayInfo? {
        val plugin = currentPlugin ?: run {
            VideoSourceManager.getDefault() ?: return null
        }.also { currentPlugin = it }
        return engine.getPlayUrl(plugin, playUrl)
    }

    /**
     * 多源并发搜索：向所有可用插件并发发起搜索，取最先返回有效结果的。
     * 成功后自动将对应插件设置为当前插件。
     *
     * @return Pair(插件, 搜索结果列表)，无结果返回 null
     */
    suspend fun searchAllPlugins(keyword: String): Pair<Plugin, List<SearchResult>>? = coroutineScope {
        val plugins = VideoSourceManager.getAll()
        if (plugins.isEmpty()) return@coroutineScope null

        Logger.debug("WebMediaSourceManager", "多源并发搜索: keyword=$keyword, 插件数=${plugins.size}")

        val winner = kotlinx.coroutines.CompletableDeferred<Pair<Plugin, List<SearchResult>>>()
        var completedCount = 0

        plugins.forEach { plugin ->
            launch {
                if (winner.isCompleted) return@launch
                val results = try {
                    engine.search(plugin, keyword)
                } catch (e: Exception) {
                    Logger.error("WebMediaSourceManager", "插件[${plugin.name}]搜索异常: ${e.message}")
                    emptyList()
                }
                Logger.debug("WebMediaSourceManager", "插件[${plugin.name}]搜索结果: ${results.size}个")
                if (results.isNotEmpty() && !winner.isCompleted) {
                    currentPlugin = plugin
                    winner.complete(Pair(plugin, results))
                }
                completedCount++
                if (completedCount >= plugins.size && !winner.isCompleted) {
                    winner.completeExceptionally(RuntimeException("所有插件均无搜索结果"))
                }
            }
        }

        try {
            val result = winner.await()
            Logger.debug("WebMediaSourceManager", "使用插件[${result.first.name}]的搜索结果: ${result.second.size}个")
            result
        } catch (e: Exception) {
            Logger.debug("WebMediaSourceManager", "所有插件均无搜索结果")
            null
        }
    }

    /**
     * 搜索番剧并获取其剧集列表（多源并发）
     * @return Pair(首个搜索结果, 剧集列表)
     */
    suspend fun searchAndGetEpisodes(animeName: String): Pair<SearchResult?, List<EpisodeInfo>> {
        val multiResult = searchAllPlugins(animeName) ?: return Pair(null, emptyList())
        val (plugin, results) = multiResult
        val first = results.first()
        val episodes = engine.getEpisodes(plugin, first.url)
        return Pair(first, episodes)
    }

    /**
     * 根据动漫名称和剧集序号获取播放地址（多源并发搜索）
     */
    suspend fun getPlayUrlByEpisode(animeName: String, episodeSort: Int): PlayInfo? {
        val (_, episodes) = searchAndGetEpisodes(animeName)
        if (episodes.isEmpty()) return null
        val target = episodes.find { it.episodeSort == episodeSort }
            ?: episodes.getOrNull(episodeSort - 1)
            ?: episodes.firstOrNull()
        return target?.let { getPlayUrl(it.url) }
    }
}
