package com.animeplayer.datasource.web

/**
 * 网页视频源配置
 *
 * 参考animeko的SelectorMediaSource设计，使用CSS选择器从网页提取视频资源
 *
 * @param name 数据源名称
 * @param baseUrl 网站基础URL
 * @param searchUrl 搜索URL模板，{keyword}会被替换为搜索关键词
 * @param searchResultSelector 搜索结果CSS选择器
 * @param searchResultLinkSelector 搜索结果链接CSS选择器（相对于searchResultSelector）
 * @param episodeListSelector 剧集列表CSS选择器
 * @param episodeSelector 剧集链接CSS选择器（相对于episodeListSelector）
 * @param matchEpisodeSortRegex 匹配剧集序号的正则表达式，使用命名分组(?<ep>...)
 * @param matchVideoUrlRegex 匹配视频URL的正则表达式
 * @param matchNestedUrlRegex 匹配嵌套页面URL的正则表达式，匹配到的URL会继续加载而非直接作为视频URL
 * @param defaultHeaders 默认请求头
 */
data class WebMediaSourceConfig(
    val name: String,
    val baseUrl: String,
    val searchUrl: String,
    val searchResultSelector: String,
    val searchResultLinkSelector: String = "a",
    val episodeListSelector: String,
    val episodeSelector: String = "a",
    val matchEpisodeSortRegex: String = """第\s*(?<ep>.+)\s*[话集]""",
    val matchVideoUrlRegex: String = """(^https?://[^\s]+\.(mp4|m3u8|flv|mkv))""",
    /** 匹配嵌套页面URL的正则表达式，匹配到的URL会继续加载而非直接作为视频URL */
    val matchNestedUrlRegex: String? = null,
    val defaultHeaders: Map<String, String> = mapOf(
        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    ),
    /** 是否需要JavaScript渲染（CEF加载页面获取内容） */
    val requiresJavaScript: Boolean = false
)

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
