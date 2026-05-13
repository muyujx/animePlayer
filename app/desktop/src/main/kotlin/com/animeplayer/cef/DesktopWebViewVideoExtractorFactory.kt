package com.animeplayer.cef

import com.animeplayer.videosource.engine.WebViewVideoExtractor
import com.animeplayer.videosource.engine.WebViewVideoExtractorFactory
import com.animeplayer.utils.logging.Logger
import kotlinx.coroutines.*
import java.io.File
import java.lang.reflect.Proxy

class DesktopWebViewVideoExtractorFactory(private val cacheDir: File) : WebViewVideoExtractorFactory {
    override fun create(): WebViewVideoExtractor {
        val available = AniCefApp.checkAvailable()
        Logger.debug("DesktopWebViewVideoExtractorFactory", "JCEF 可用: $available, java.home=${System.getProperty("java.home")}")
        return if (available) CefReflectVideoExtractor(cacheDir) else NoopVideoExtractor()
    }
    companion object {
        fun dispose() { try { AniCefApp.dispose() } catch (_: Exception) {} }
    }
}

private class CefReflectVideoExtractor(private val cacheDir: File) : WebViewVideoExtractor {

    private object C {
        val cefClientCls by lazy { Class.forName("org.cef.CefClient") }
        val cefBrowserCls by lazy { Class.forName("org.cef.browser.CefBrowser") }
        val cefFrameCls by lazy { Class.forName("org.cef.browser.CefFrame") }
        val cefRequestCls by lazy { Class.forName("org.cef.network.CefRequest") }
        val cefRenderingCls by lazy { Class.forName("org.cef.browser.CefRendering") }
        val cefReqCtxCls by lazy { Class.forName("org.cef.browser.CefRequestContext") }
        val cefReqCtxHandlerCls by lazy { Class.forName("org.cef.handler.CefRequestContextHandler") }
        val cefResReqHandlerCls by lazy { Class.forName("org.cef.handler.CefResourceRequestHandler") }
        val cefResReqAdapterCls by lazy { Class.forName("org.cef.handler.CefResourceRequestHandlerAdapter") }
        val cefLoadHandlerCls by lazy { Class.forName("org.cef.handler.CefLoadHandler") }
        val cefLoadAdapterCls by lazy { Class.forName("org.cef.handler.CefLoadHandlerAdapter") }
        val cefStringVisitorCls by lazy { Class.forName("org.cef.callback.CefStringVisitor") }
        val renderingDefault by lazy { cefRenderingCls.getField("DEFAULT").get(null) }
    }

    override suspend fun extractVideoUrl(pageUrl: String, videoUrlPattern: String, timeoutMillis: Long, nestedUrlPattern: Regex?): String? = withContext(Dispatchers.IO) {
        try { AniCefApp.initialize(cacheDir) } catch (e: Exception) { return@withContext null }
        val client = AniCefApp.createClient() ?: return@withContext null
        val regex = Regex(videoUrlPattern)
        val deferred = CompletableDeferred<String>()

        val resHandler = Proxy.newProxyInstance(C.cefResReqHandlerCls.classLoader, arrayOf(C.cefResReqHandlerCls),
            java.lang.reflect.InvocationHandler { _, method, args ->
                if (method.name == "onBeforeResourceLoad") {
                    val url = (args?.getOrNull(2)?.let { C.cefRequestCls.getMethod("getURL").invoke(it) }) as? String
                    if (url != null && regex.containsMatchIn(url)) { deferred.complete(url); return@InvocationHandler true }
                }
                val d = Proxy.newProxyInstance(C.cefResReqAdapterCls.classLoader, arrayOf(C.cefResReqAdapterCls),
                    java.lang.reflect.InvocationHandler { _, _, _ -> null })
                method.invoke(d, *(args ?: emptyArray()))
            })
        val reqCtx = C.cefReqCtxCls.getMethod("createContext", C.cefReqCtxHandlerCls).invoke(null,
            Proxy.newProxyInstance(C.cefReqCtxHandlerCls.classLoader, arrayOf(C.cefReqCtxHandlerCls),
                java.lang.reflect.InvocationHandler { _, m, a -> if (m.name == "getResourceRequestHandler") resHandler else null }))!!
        val browser = C.cefClientCls.getMethod("createBrowser", String::class.java, C.cefRenderingCls, java.lang.Boolean.TYPE, C.cefReqCtxCls)
            .invoke(client, pageUrl, C.renderingDefault, true, reqCtx) ?: run { C.cefClientCls.getMethod("dispose").invoke(client); return@withContext null }
        try {
            C.cefBrowserCls.getMethod("setCloseAllowed").invoke(browser)
            C.cefBrowserCls.getMethod("createImmediately").invoke(browser)
        } catch (e: Exception) { return@withContext null }
        try {
            withTimeoutOrNull(timeoutMillis) { deferred.await() }
        } finally {
            try { C.cefBrowserCls.getMethod("close", java.lang.Boolean.TYPE).invoke(browser, true) } catch (_: Exception) {}
            try { C.cefClientCls.getMethod("dispose").invoke(client) } catch (_: Exception) {}
        }
    }

    override suspend fun loadPageContent(pageUrl: String, timeoutMillis: Long): String? = withContext(Dispatchers.IO) {
        try {
            AniCefApp.initialize(cacheDir)
        } catch (e: Exception) {
            Logger.error("CefReflectVideoExtractor", "JCEF 初始化失败: ${e.message}", e)
            return@withContext null
        }
        val client = AniCefApp.createClient()
        if (client == null) {
            Logger.error("CefReflectVideoExtractor", "创建 CEF 客户端失败")
            return@withContext null
        }
        val deferred = CompletableDeferred<String>()

        val loadHandler = Proxy.newProxyInstance(C.cefLoadHandlerCls.classLoader, arrayOf(C.cefLoadHandlerCls),
            java.lang.reflect.InvocationHandler { _, method, args ->
                if (method.name == "onLoadEnd") {
                    val frame = args?.getOrNull(1)
                    if (frame != null && !deferred.isCompleted) {
                        try {
                            if (C.cefFrameCls.getMethod("isMain").invoke(frame) as? Boolean == true) {
                                val visitor = Proxy.newProxyInstance(C.cefStringVisitorCls.classLoader, arrayOf(C.cefStringVisitorCls),
                                    java.lang.reflect.InvocationHandler { _, m, a ->
                                        if (m.name == "visit") (a?.getOrNull(0) as? String)?.let { deferred.complete(it) }; null
                                    })
                                C.cefFrameCls.getMethod("getSource", C.cefStringVisitorCls).invoke(frame, visitor)
                            }
                        } catch (_: Exception) { if (!deferred.isCompleted) deferred.complete("") }
                    }
                }
                val d = Proxy.newProxyInstance(C.cefLoadAdapterCls.classLoader, arrayOf(C.cefLoadAdapterCls),
                    java.lang.reflect.InvocationHandler { _, _, _ -> null })
                method.invoke(d, *(args ?: emptyArray()))
            })
        C.cefClientCls.getMethod("addLoadHandler", C.cefLoadHandlerCls).invoke(client, loadHandler)
        val globalCtx = C.cefReqCtxCls.getMethod("getGlobalContext").invoke(null)
        val browser = C.cefClientCls.getMethod("createBrowser", String::class.java, C.cefRenderingCls, java.lang.Boolean.TYPE, C.cefReqCtxCls)
            .invoke(client, pageUrl, C.renderingDefault, true, globalCtx) ?: run { C.cefClientCls.getMethod("dispose").invoke(client); return@withContext null }
        try {
            C.cefBrowserCls.getMethod("setCloseAllowed").invoke(browser)
            C.cefBrowserCls.getMethod("createImmediately").invoke(browser)
        } catch (e: Exception) { return@withContext null }
        try {
            withTimeoutOrNull(timeoutMillis) { deferred.await() }
        } finally {
            try { C.cefBrowserCls.getMethod("close", java.lang.Boolean.TYPE).invoke(browser, true) } catch (_: Exception) {}
            try { C.cefClientCls.getMethod("dispose").invoke(client) } catch (_: Exception) {}
        }
    }
}

private class NoopVideoExtractor : WebViewVideoExtractor {
    override suspend fun extractVideoUrl(pageUrl: String, videoUrlPattern: String, timeoutMillis: Long, nestedUrlPattern: Regex?): String? = null
    override suspend fun loadPageContent(pageUrl: String, timeoutMillis: Long): String? = null
}
