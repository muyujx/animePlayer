package com.animeplayer

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.animeplayer.datasource.web.WebViewVideoExtractor
import com.animeplayer.datasource.web.WebViewVideoExtractorFactory
import com.animeplayer.utils.logging.Logger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Android 平台的 WebViewVideoExtractorFactory 实现
 * 使用 Android WebView 来加载 JS 页面并提取视频地址
 */
class AndroidWebViewVideoExtractorFactory : WebViewVideoExtractorFactory {
    override fun create(): WebViewVideoExtractor = AndroidWebViewVideoExtractor()
}

private class AndroidWebViewVideoExtractor : WebViewVideoExtractor {
    
    override suspend fun extractVideoUrl(
        pageUrl: String,
        videoUrlPattern: String,
        timeoutMillis: Long
    ): String? = withContext(Dispatchers.Main) {
        try {
            val context = AndroidPlatformContext.context
            if (context == null) {
                Logger.error("AndroidWebViewVideoExtractor", "Android Context 未初始化")
                return@withContext null
            }
            
            val deferred = CompletableDeferred<String?>()
            val regex = Regex(videoUrlPattern)
            
            val webView = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url?.toString()
                        if (url != null && regex.containsMatchIn(url)) {
                            if (!deferred.isCompleted) {
                                deferred.complete(url)
                            }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                    
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // 页面加载完成后等待一段时间，如果没有拦截到视频地址则返回 null
                        view?.postDelayed({
                            if (!deferred.isCompleted) {
                                deferred.complete(null)
                            }
                        }, 5000)
                    }
                    
                    override fun onReceivedError(
                        view: WebView?,
                        errorCode: Int,
                        description: String?,
                        failingUrl: String?
                    ) {
                        super.onReceivedError(view, errorCode, description, failingUrl)
                        Logger.error("AndroidWebViewVideoExtractor", "WebView 错误: $errorCode - $description")
                        if (!deferred.isCompleted) {
                            deferred.complete(null)
                        }
                    }
                }
            }
            
            webView.loadUrl(pageUrl)
            
            val result = withTimeoutOrNull(timeoutMillis) { deferred.await() }
            
            // 清理 WebView
            webView.stopLoading()
            webView.destroy()
            
            result
        } catch (e: Exception) {
            Logger.error("AndroidWebViewVideoExtractor", "提取视频 URL 失败: ${e.message}", e)
            null
        }
    }
    
    override suspend fun loadPageContent(
        pageUrl: String,
        timeoutMillis: Long
    ): String? = withContext(Dispatchers.Main) {
        try {
            val context = AndroidPlatformContext.context
            if (context == null) {
                Logger.error("AndroidWebViewVideoExtractor", "Android Context 未初始化")
                return@withContext null
            }
            
            Logger.debug("AndroidWebViewVideoExtractor", "开始加载页面: $pageUrl")
            val deferred = CompletableDeferred<String?>()
            
            val webView = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        Logger.debug("AndroidWebViewVideoExtractor", "页面加载完成: $url")
                        // 等待 JavaScript 渲染完成后再获取页面内容
                        view?.postDelayed({
                            Logger.debug("AndroidWebViewVideoExtractor", "开始获取页面HTML")
                            view.evaluateJavascript(
                                "(function() { return document.documentElement.outerHTML; })()"
                            ) { html ->
                                Logger.debug("AndroidWebViewVideoExtractor", "获取到HTML, 长度: ${html?.length ?: 0}")
                                if (!deferred.isCompleted) {
                                    deferred.complete(html)
                                }
                            }
                        }, 3000) // 等待 3 秒让 JavaScript 完全执行
                    }
                    
                    override fun onReceivedError(
                        view: WebView?,
                        errorCode: Int,
                        description: String?,
                        failingUrl: String?
                    ) {
                        super.onReceivedError(view, errorCode, description, failingUrl)
                        Logger.error("AndroidWebViewVideoExtractor", "WebView 错误: $errorCode - $description")
                        if (!deferred.isCompleted) {
                            deferred.complete(null)
                        }
                    }
                }
            }
            
            webView.loadUrl(pageUrl)
            
            val result = withTimeoutOrNull(timeoutMillis) { deferred.await() }
            
            Logger.debug("AndroidWebViewVideoExtractor", "loadPageContent 结果: ${if (result != null) "成功(${result.length}字符)" else "失败"}")
            
            // 清理 WebView
            webView.stopLoading()
            webView.destroy()
            
            result?.let { 
                // 移除 JavaScript 转义的引号
                if (it.startsWith("\"") && it.endsWith("\"")) {
                    it.substring(1, it.length - 1).replace("\\\"", "\"").replace("\\n", "\n")
                } else {
                    it
                }
            }
        } catch (e: Exception) {
            Logger.error("AndroidWebViewVideoExtractor", "加载页面内容失败: ${e.message}", e)
            null
        }
    }
}
