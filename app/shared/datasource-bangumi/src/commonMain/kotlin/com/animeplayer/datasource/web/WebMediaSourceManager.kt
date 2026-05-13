package com.animeplayer.datasource.web

import com.animeplayer.bangumi.BangumiHttpClient
import io.ktor.client.HttpClient

/**
 * 网页视频源管理器
 */
class WebMediaSourceManager(
    httpClient: HttpClient = BangumiHttpClient.create()
) {
    private var currentSource = WebMediaSourcePresets.getDefault()
    private val engine = WebMediaSourceEngine(httpClient, factoryProvider = { webViewVideoExtractorFactory })

    companion object {
        var webViewVideoExtractorFactory: WebViewVideoExtractorFactory? = null
    }

    fun setCurrentSourceByName(name: String): Boolean {
        val s = WebMediaSourcePresets.getByName(name) ?: return false
        currentSource = s
        return true
    }
    fun getCurrentSource() = currentSource

    suspend fun search(keyword: String) = engine.search(currentSource, keyword)
    suspend fun getEpisodes(detailUrl: String) = engine.getEpisodes(currentSource, detailUrl)
    suspend fun getPlayUrl(playUrl: String) = engine.getPlayUrl(currentSource, playUrl)

    suspend fun searchAndGetEpisodes(animeName: String): Pair<SearchResult?, List<EpisodeInfo>> {
        val results = search(animeName)
        if (results.isEmpty()) return Pair(null, emptyList())
        val first = results.first()
        return Pair(first, getEpisodes(first.url))
    }

    suspend fun getPlayUrlByEpisode(animeName: String, episodeSort: Int): PlayInfo? {
        val (_, episodes) = searchAndGetEpisodes(animeName)
        if (episodes.isEmpty()) return null
        val target = episodes.find { it.episodeSort == episodeSort }
            ?: episodes.getOrNull(episodeSort - 1)
            ?: episodes.firstOrNull()
        return target?.let { getPlayUrl(it.url) }
    }
}
