package com.animeplayer.datasource.web

/**
 * WebView视频提取器接口
 *
 * 使用WebView加载页面并提取视频资源URL或页面内容。
 */
interface WebViewVideoExtractor {
    /**
     * 提取视频资源URL
     */
    suspend fun extractVideoUrl(
        pageUrl: String,
        videoUrlPattern: String = """\.(m3u8|mp4|flv|mkv)""",
        timeoutMillis: Long = 30000,
        nestedUrlPattern: Regex? = null
    ): String?

    /**
     * 加载页面并获取渲染后的HTML内容（用于需要JS渲染的网站）
     */
    suspend fun loadPageContent(
        pageUrl: String,
        timeoutMillis: Long = 30000
    ): String? = null
}
