package com.animeplayer.datasource.web

import com.animeplayer.utils.logging.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLQueryComponent
import org.jsoup.Jsoup

/**
 * WebView视频提取器工厂接口
 */
interface WebViewVideoExtractorFactory {
    fun create(): WebViewVideoExtractor
}

/**
 * 网页视频源解析引擎
 *
 * CSS选择器搜索番剧和解析剧集列表，视频地址通过 WebView（CEF）拦截提取。
 */
class WebMediaSourceEngine(
    private val httpClient: HttpClient,
    private val factoryProvider: () -> WebViewVideoExtractorFactory? = { null }
) {
    suspend fun search(config: WebMediaSourceConfig, keyword: String): List<SearchResult> {
        val encodedKeyword = keyword.encodeURLQueryComponent()
        val searchUrl = config.searchUrl.replace("{keyword}", encodedKeyword)
        Logger.debug("WebMediaSourceEngine", "搜索: keyword=$keyword, 数据源=${config.name}, jsRequired=${config.requiresJavaScript}")

        return try {
            val html = fetchPageContent(searchUrl, config)
            val document = Jsoup.parse(html)
            val elements = document.select(config.searchResultSelector)

            Logger.debug("WebMediaSourceEngine", "搜索结果: ${elements.size}个, HTML长度=${html.length}")
            if (elements.isEmpty()) {
                Logger.debug("WebMediaSourceEngine", "搜索无结果，HTML前3000字符: ${html.take(3000)}")
                // 打印页面中所有可能的搜索结果容器
                val allLists = document.select("ul, .list, .search-list, .hl-one-list, .hl-item-list, .search-result")
                Logger.debug("WebMediaSourceEngine", "页面中的列表元素: ${allLists.size}个")
                allLists.take(10).forEach { list ->
                    Logger.debug("WebMediaSourceEngine", "列表元素: ${list.tagName()}.${list.className()}, 子元素数: ${list.children().size}")
                    // 打印前3个子元素
                    list.children().take(3).forEach { child ->
                        Logger.debug("WebMediaSourceEngine", "  子元素: ${child.tagName()}.${child.className()}, text: ${child.text().take(50)}")
                    }
                }
            }

            elements.mapNotNull { element ->
                val linkElement = if (config.searchResultLinkSelector.isNotEmpty())
                    element.selectFirst(config.searchResultLinkSelector) else element
                val title = element.text().trim()
                val relativeUrl = linkElement?.attr("href") ?: return@mapNotNull null
                val url = resolveUrl(config.baseUrl, relativeUrl)
                val coverUrl = element.selectFirst("img")?.let {
                    val src = it.attr("src").ifEmpty { it.attr("data-src") }
                    if (src.isNotEmpty()) resolveUrl(config.baseUrl, src) else null
                }
                if (title.isNotEmpty() && url.isNotEmpty())
                    SearchResult(title = title, url = url, coverUrl = coverUrl) else null
            }
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "搜索失败: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getEpisodes(config: WebMediaSourceConfig, detailUrl: String): List<EpisodeInfo> {
        Logger.debug("WebMediaSourceEngine", "获取剧集: detailUrl=$detailUrl, 数据源=${config.name}")

        return try {
            val html = fetchPageContent(detailUrl, config)
            val document = Jsoup.parse(html)
            val episodeLists = document.select(config.episodeListSelector)

            val episodes = episodeLists.flatMap { epList ->
                epList.select(config.episodeSelector).mapNotNull { element ->
                    val title = element.text().trim()
                    val url = resolveUrl(config.baseUrl, element.attr("href"))
                    val sort = extractEpisodeSort(title, config.matchEpisodeSortRegex)
                    if (title.isNotEmpty() && url.isNotEmpty())
                        EpisodeInfo(title = title, url = url, episodeSort = sort) else null
                }
            }

            Logger.debug("WebMediaSourceEngine", "剧集: ${episodes.size}个, HTML长度=${html.length}")
            if (episodes.isEmpty()) {
                Logger.debug("WebMediaSourceEngine", "剧集无结果，HTML前500: ${html.take(500)}")
            }
            episodes
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "获取剧集失败: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getPlayUrl(config: WebMediaSourceConfig, playUrl: String): PlayInfo? {
        Logger.debug("WebMediaSourceEngine", "获取播放地址: playUrl=$playUrl")
        val factory = factoryProvider() ?: return null
        val extractor = factory.create()
        val videoUrl = extractor.extractVideoUrl(playUrl, config.matchVideoUrlRegex)
            ?: return null
        Logger.debug("WebMediaSourceEngine", "提取到视频URL: $videoUrl")
        return PlayInfo(videoUrl = videoUrl, referer = playUrl, headers = config.defaultHeaders)
    }

    private suspend fun fetchPageContent(url: String, config: WebMediaSourceConfig): String {
        return if (config.requiresJavaScript) {
            fetchPageWithCef(url)
        } else {
            fetchPage(url, config)
        }
    }

    private suspend fun fetchPageWithCef(url: String): String {
        val factory = factoryProvider()
            ?: throw RuntimeException("WebViewVideoExtractorFactory 未配置，无法加载JS页面。\n请确保已设置 WebMediaSourceManager.webViewVideoExtractorFactory")
        val extractor = factory.create()
        Logger.debug("WebMediaSourceEngine", "使用WebView加载页面: $url")
        val html = extractor.loadPageContent(url)
        if (html == null) {
            Logger.error("WebMediaSourceEngine", "WebView加载页面失败: $url")
            throw RuntimeException("WebView加载页面失败: $url")
        }
        Logger.debug("WebMediaSourceEngine", "WebView加载页面成功, HTML长度: ${html.length}")
        return html
    }

    private suspend fun fetchPage(url: String, config: WebMediaSourceConfig): String {
        val response = httpClient.get(url) {
            config.defaultHeaders.forEach { (k, v) -> header(k, v) }
        }
        return response.bodyAsText()
    }

    private fun resolveUrl(baseUrl: String, relativeUrl: String): String {
        if (relativeUrl.startsWith("http")) return relativeUrl
        val base = baseUrl.trimEnd('/')
        return when {
            relativeUrl.startsWith("/") -> {
                val i = base.indexOf("/", base.indexOf("://") + 3)
                (if (i > 0) base.substring(0, i) else base) + relativeUrl
            }
            relativeUrl.startsWith("./") -> base + relativeUrl.removePrefix(".")
            else -> base.substring(0, base.lastIndexOf("/") + 1) + relativeUrl
        }
    }

    private fun extractEpisodeSort(title: String, pattern: String): Int? {
        val m = Regex(pattern).find(title) ?: return null
        val ep = m.groups["ep"]?.value ?: return null
        ep.toIntOrNull()?.let { return it }
        return Regex("""\d+""").find(ep)?.value?.toIntOrNull()
    }
}
