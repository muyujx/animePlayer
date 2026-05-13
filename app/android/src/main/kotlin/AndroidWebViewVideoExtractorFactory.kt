package com.animeplayer

import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.animeplayer.videosource.engine.WebViewVideoExtractor
import com.animeplayer.videosource.engine.WebViewVideoExtractorFactory
import com.animeplayer.utils.logging.Logger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentSkipListSet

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
        timeoutMillis: Long,
        nestedUrlPattern: Regex?
    ): String? = withContext(Dispatchers.Main) {
        try {
            val context = AndroidPlatformContext.context
            if (context == null) {
                Logger.error("AndroidWebViewVideoExtractor", "Android Context 未初始化")
                return@withContext null
            }
            
            val deferred = CompletableDeferred<String?>()
            val regex = Regex(videoUrlPattern)
            // 跟踪已加载的嵌套页面URL，避免无限循环
            val loadedNestedUrls = ConcurrentSkipListSet<String>()
            loadedNestedUrls.add(pageUrl)
            
            /**
             * 处理拦截到的URL
             * @return true 表示URL已消费（是视频URL），false 表示未消费
             */
            fun handleUrl(url: String): Boolean {
                // 先检查是否是嵌套页面URL，如果是则不拦截，让WebView继续加载
                if (nestedUrlPattern != null && nestedUrlPattern.containsMatchIn(url)) {
                    Logger.debug("AndroidWebViewVideoExtractor", "检测到嵌套页面URL，跳过拦截: $url")
                    return false
                }
                // 检查是否是视频URL（支持正则捕获组，捕获组优先）
                val match = regex.find(url)
                if (match != null) {
                    val videoUrl = match.groupValues.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: match.value
                    if (!deferred.isCompleted) {
                        Logger.debug("AndroidWebViewVideoExtractor", "拦截到视频URL: $videoUrl")
                        deferred.complete(videoUrl)
                    }
                    return true
                }
                return false
            }
            
            val webView = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                // 允许HTTPS页面加载HTTP资源（混合内容）
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                
                // 注入JS监控视频URL的脚本
                val jsHook = """
                    (function() {
                        // 监控 video 元素的 src 属性
                        var observer = new MutationObserver(function(mutations) {
                            mutations.forEach(function(m) {
                                var target = m.target;
                                if (target.tagName === 'VIDEO' && target.src) {
                                    window.location = 'animeplayer:video?url=' + encodeURIComponent(target.src);
                                }
                            });
                        });
                        observer.observe(document, {subtree: true, attributes: true, attributeFilter: ['src']});
                        
                        // 定期检查 video 元素
                        setInterval(function() {
                            var videos = document.querySelectorAll('video');
                            for (var i = 0; i < videos.length; i++) {
                                if (videos[i].src && videos[i].src.indexOf('blob:') !== 0) {
                                    window.location = 'animeplayer:video?url=' + encodeURIComponent(videos[i].src);
                                }
                            }
                        }, 1000);
                        
                        // 拦截 XHR 请求
                        var origOpen = XMLHttpRequest.prototype.open;
                        XMLHttpRequest.prototype.open = function(method, url) {
                            if (url && (url.indexOf('.m3u8') > -1 || url.indexOf('.mp4') > -1 || url.indexOf('.flv') > -1)) {
                                window.location = 'animeplayer:video?url=' + encodeURIComponent(url);
                            }
                            return origOpen.apply(this, arguments);
                        };
                        
                        // 拦截 fetch 请求
                        var origFetch = window.fetch;
                        window.fetch = function(url, opts) {
                            if (typeof url === 'string' && (url.indexOf('.m3u8') > -1 || url.indexOf('.mp4') > -1 || url.indexOf('.flv') > -1)) {
                                window.location = 'animeplayer:video?url=' + encodeURIComponent(url);
                            }
                            return origFetch.apply(this, arguments);
                        };
                    })();
                """.trimIndent()
                
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)
                        // 诊断：打印含 m3u8 的URL
                        if (url.contains("m3u8")) {
                            Logger.debug("AndroidWebViewVideoExtractor", "shouldInterceptRequest: m3u8 URL = $url")
                        }
                        if (handleUrl(url)) {
                            return WebResourceResponse(
                                "text/plain", "UTF-8", 500,
                                "Internal Server Error",
                                mapOf(),
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                    
                    override fun onLoadResource(view: WebView?, url: String?) {
                        if (url != null) {
                            if (url.contains("m3u8")) {
                                Logger.debug("AndroidWebViewVideoExtractor", "onLoadResource: m3u8 URL = $url")
                            }
                            handleUrl(url)
                        }
                        super.onLoadResource(view, url)
                    }
                    
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // 注入JS钩子监控视频URL（包括iframe内的视频）
                        view?.evaluateJavascript(jsHook, null)
                        // 定期重新注入（因为iframe加载后需要重新注入）
                        view?.postDelayed({
                            if (!deferred.isCompleted) {
                                view.evaluateJavascript(jsHook, null)
                            }
                        }, 3000)
                        // 超时返回null
                        view?.postDelayed({
                            if (!deferred.isCompleted) {
                                deferred.complete(null)
                            }
                        }, 15000)
                    }
                    
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url?.toString() ?: return false
                        // 拦截自定义协议的视频URL回调
                        if (url.startsWith("animeplayer:video?url=")) {
                            val videoUrl = url.removePrefix("animeplayer:video?url=")
                            val decodedUrl = java.net.URLDecoder.decode(videoUrl, "UTF-8")
                            Logger.debug("AndroidWebViewVideoExtractor", "JS钩子捕获到视频URL: $decodedUrl")
                            if (!deferred.isCompleted) {
                                deferred.complete(decodedUrl)
                            }
                            return true
                        }
                        return false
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
                    
                    override fun onReceivedHttpError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        errorResponse: WebResourceResponse?
                    ) {
                        super.onReceivedHttpError(view, request, errorResponse)
                        val isMainFrame = request?.isForMainFrame == true
                        val statusCode = errorResponse?.statusCode ?: 0
                        if (isMainFrame && statusCode >= 400) {
                            Logger.error("AndroidWebViewVideoExtractor", "主页面HTTP错误: $statusCode")
                            if (!deferred.isCompleted) {
                                deferred.complete(null)
                            }
                        }
                    }
                    
                    override fun onReceivedSslError(
                        view: WebView?,
                        handler: SslErrorHandler?,
                        error: SslError?
                    ) {
                        Logger.error("AndroidWebViewVideoExtractor", "SSL错误: ${error?.primaryError}")
                        handler?.cancel()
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
                // 允许HTTPS页面加载HTTP资源（混合内容）
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                
                // 用于 evaluateJavascript 回退方案的全局变量名
                val callbackVar = "__ani_html_${System.currentTimeMillis()}"
                
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        Logger.debug("AndroidWebViewVideoExtractor", "页面加载完成: $url")
                        // 等待 JavaScript 渲染完成后再获取页面内容
                        view?.postDelayed({
                            if (deferred.isCompleted) return@postDelayed
                            Logger.debug("AndroidWebViewVideoExtractor", "开始获取页面HTML")
                            
                            // 方案1: 优先使用 evaluateJavascript
                            var callbackFired = false
                            view.evaluateJavascript(
                                "(function() { return document.documentElement.outerHTML; })()"
                            ) { html ->
                                callbackFired = true
                                Logger.debug("AndroidWebViewVideoExtractor", "evaluateJavascript 获取到HTML, 长度: ${html?.length ?: 0}")
                                if (!deferred.isCompleted) {
                                    deferred.complete(html)
                                }
                            }
                            
                            // 方案2: 回退 - 如果 evaluateJavascript 回调在 3 秒内未触发，
                            // 使用 loadUrl("javascript:...") 方案注入脚本获取HTML
                            view.postDelayed({
                                if (callbackFired || deferred.isCompleted) return@postDelayed
                                Logger.debug("AndroidWebViewVideoExtractor", "evaluateJavascript 回调未触发，尝试 loadUrl javascript 方案")
                                try {
                                    // 注入脚本：将 HTML 存入全局变量
                                    view.loadUrl(
                                        "javascript:(function(){" +
                                            "try{" +
                                                "window['$callbackVar']=document.documentElement.outerHTML;" +
                                            "}catch(e){" +
                                                "window['$callbackVar']='ERROR:'+e.message;" +
                                            "}" +
                                        "})()"
                                    )
                                    // 轮询等待结果
                                    view.postDelayed({
                                        if (deferred.isCompleted) return@postDelayed
                                        view.evaluateJavascript("(function(){return window['$callbackVar']||'';})()") { html ->
                                            Logger.debug("AndroidWebViewVideoExtractor", "loadUrl方案获取到HTML, 长度: ${html?.length ?: 0}")
                                            if (!deferred.isCompleted) {
                                                if (html.isNullOrBlank() || html == "\"\"") {
                                                    Logger.error("AndroidWebViewVideoExtractor", "loadUrl方案也未获取到HTML")
                                                    deferred.complete(null)
                                                } else {
                                                    deferred.complete(html)
                                                }
                                            }
                                        }
                                    }, 2000) // 等待注入脚本执行
                                } catch (e: Exception) {
                                    Logger.error("AndroidWebViewVideoExtractor", "loadUrl javascript 方案失败: ${e.message}")
                                    if (!deferred.isCompleted) {
                                        deferred.complete(null)
                                    }
                                }
                            }, 3000)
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
                    
                    override fun onReceivedHttpError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        errorResponse: WebResourceResponse?
                    ) {
                        super.onReceivedHttpError(view, request, errorResponse)
                        // 对主页面的 4xx/5xx 错误视为失败
                        val isMainFrame = request?.isForMainFrame == true
                        val statusCode = errorResponse?.statusCode ?: 0
                        if (isMainFrame && statusCode >= 400) {
                            Logger.error("AndroidWebViewVideoExtractor", "主页面HTTP错误: $statusCode")
                            if (!deferred.isCompleted) {
                                deferred.complete(null)
                            }
                        }
                    }
                    
                    override fun onReceivedSslError(
                        view: WebView?,
                        handler: SslErrorHandler?,
                        error: SslError?
                    ) {
                        // SSL 错误时取消加载
                        Logger.error("AndroidWebViewVideoExtractor", "SSL错误: ${error?.primaryError}")
                        handler?.cancel()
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
