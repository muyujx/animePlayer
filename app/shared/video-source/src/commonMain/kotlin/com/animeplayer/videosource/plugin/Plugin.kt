package com.animeplayer.videosource.plugin

import kotlinx.serialization.Serializable

/**
 * 站点插件，描述一个视频站点的规则
 *
 * 使用 XPath 选择器从网页提取搜索列表、剧集列表和视频 URL。
 */
@Serializable
data class Plugin(
    val api: String = "1",
    val type: String = "anime",
    val name: String,
    val version: String = "1.0",
    val baseUrl: String,
    /** 搜索URL模板，@keyword 会被替换为搜索关键词 */
    val searchURL: String = "",
    /** XPath: 搜索结果容器 */
    val searchList: String = "",
    /** XPath: 结果名称 */
    val searchName: String = "",
    /** XPath: 结果链接（/@href） */
    val searchResult: String = "",
    /** XPath: 封面图（/@src） */
    val searchCover: String = "",
    /** XPath: 剧集路线容器 */
    val chapterRoads: String = "",
    /** XPath: 单集链接 */
    val chapterResult: String = "",
    /** 是否使用 WebView */
    val useWebview: Boolean = true,
    /** 是否使用旧版 iframe 解析 */
    val useLegacyParser: Boolean = false,
    /** 是否启用广告过滤 */
    val adBlocker: Boolean = false,
    /** 自定义 UA（空则默认） */
    val userAgent: String = "",
    /** 自定义 Referer（空则用baseUrl） */
    val referer: String = "",
    /** 匹配视频URL的正则 */
    val matchVideoUrlRegex: String = """(https?://[^\s]+\.(m3u8|mp4|flv|mkv))""",
    /** 匹配嵌套页面URL的正则，匹配到的URL会继续加载而非直接作为视频URL */
    val matchNestedUrlRegex: String? = null,
    /** 默认请求头 */
    val defaultHeaders: Map<String, String> = emptyMap()
) {
    /**
     * 获取实际使用的 User-Agent
     */
    fun getEffectiveUserAgent(): String = userAgent.ifEmpty {
        defaultHeaders["User-Agent"] ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }

    /**
     * 获取实际使用的 Referer
     */
    fun getEffectiveReferer(): String = referer.ifEmpty { "$baseUrl/" }

    /**
     * 获取合并后的请求头
     */
    fun getMergedHeaders(): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        val ua = getEffectiveUserAgent()
        if (ua.isNotEmpty()) headers["User-Agent"] = ua
        val ref = getEffectiveReferer()
        if (ref.isNotEmpty()) headers["Referer"] = ref
        headers.putAll(defaultHeaders)
        return headers
    }
}
