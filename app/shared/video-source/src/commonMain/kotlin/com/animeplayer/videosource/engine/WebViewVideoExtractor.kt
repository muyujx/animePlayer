package com.animeplayer.videosource.engine

/**
 * WebView视频提取器接口
 *
 * 使用WebView加载页面并提取视频资源URL或页面内容。
 */
interface WebViewVideoExtractor {
    /**
     * 提取视频资源URL
     * @param pageUrl 页面URL
     * @param videoUrlPattern 视频URL匹配正则
     * @param timeoutMillis 超时毫秒数
     * @param nestedUrlPattern 嵌套页面URL正则，匹配到的URL将继续加载而非作为视频URL
     * @return 视频URL，未找到返回null
     */
    suspend fun extractVideoUrl(
        pageUrl: String,
        videoUrlPattern: String = """\.(m3u8|mp4|flv|mkv)""",
        timeoutMillis: Long = 30000,
        nestedUrlPattern: Regex? = null
    ): String?

    /**
     * 加载页面并获取渲染后的HTML内容（用于需要JS渲染的网站）
     * @param pageUrl 页面URL
     * @param timeoutMillis 超时毫秒数
     * @return HTML内容，失败返回null
     */
    suspend fun loadPageContent(
        pageUrl: String,
        timeoutMillis: Long = 30000
    ): String? = null
}

/**
 * WebView视频提取器工厂接口
 */
interface WebViewVideoExtractorFactory {
    fun create(): WebViewVideoExtractor
}
