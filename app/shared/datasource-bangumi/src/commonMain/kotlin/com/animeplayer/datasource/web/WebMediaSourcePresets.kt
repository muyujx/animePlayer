package com.animeplayer.datasource.web

/**
 * 预设的网页视频源配置
 */
object WebMediaSourcePresets {

    private const val VIDEO_URL_REGEX =
        """(^https?://(?!.*https?://).+((\.mp4)|(\.mkv)|(\.flv)|(m3u8)).*(\?.+)?)|(akamaized)|(bilivideo\.com)"""

    val HaiXing = WebMediaSourceConfig(
        name = "海星动漫",
        baseUrl = "https://www.haixingdmx.com",
        searchUrl = "https://www.haixingdmx.com/s_all?ex=1&kw={keyword}",
        searchResultSelector = ".lpic ul li",
        searchResultLinkSelector = "h2 a",
        episodeListSelector = ".movurl ul",
        episodeSelector = "li a",
        matchEpisodeSortRegex = """第\s*(?<ep>\d+)\s*[话集]""",
        matchVideoUrlRegex = VIDEO_URL_REGEX,
        defaultHeaders = mapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            "Referer" to "https://www.haixingdmx.com/"
        )
    )

    val FengLing = WebMediaSourceConfig(
        name = "风铃动漫",
        baseUrl = "https://www.aafun.cc",
        searchUrl = "https://www.aafun.cc/feng-s.html?wd={keyword}&submit=",
        searchResultSelector = ".hl-one-list li",
        searchResultLinkSelector = ".hl-item-title a",
        episodeListSelector = ".hl-list-wrap",
        episodeSelector = ".hl-plays-list li a",
        matchEpisodeSortRegex = """第\s*(?<ep>.+)\s*[话集]""",
        matchVideoUrlRegex = VIDEO_URL_REGEX,
        // 匹配播放器iframe URL: /player/?url=...
        // 当拦截到此URL时，WebView会继续加载该页面以获取实际视频地址
        matchNestedUrlRegex = """.+/player/\?.+""",
        defaultHeaders = mapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            "Referer" to "https://www.aafun.cc/"
        ),
        // 搜索和剧集列表页面不需要JS渲染，HTTP GET即可获取HTML
        // 视频URL提取通过WebView拦截网络请求实现，不依赖此标志
        requiresJavaScript = false
    )

    fun getAll(): List<WebMediaSourceConfig> = listOf(FengLing, HaiXing)
    fun getByName(name: String): WebMediaSourceConfig? = getAll().find { it.name == name }
    fun getDefault(): WebMediaSourceConfig = FengLing
}
