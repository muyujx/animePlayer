package com.animeplayer.cef

import com.animeplayer.utils.logging.Logger
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.lang.reflect.Proxy
import javax.swing.SwingUtilities

/**
 * CEF (Chromium Embedded Framework) 浏览器管理器
 * 
 * 使用反射访问 JCEF API（由 JBR 运行时提供）。
 * 使用 kotlin.jvm + compose.desktop.application 时，./gradlew run 自动使用 JBR。
 */
object AniCefApp {

    @Volatile private var appInstance: Any? = null
    private val lock = Mutex()

    fun checkAvailable(): Boolean = try {
        Class.forName("org.cef.CefApp"); true
    } catch (e: Exception) { false }

    suspend fun initialize(cacheDir: File) {
        if (appInstance != null) return
        if (!checkAvailable()) {
            Logger.warn("AniCefApp", "JCEF 不可用，需要 JBR (JetBrains Runtime) 运行时")
            Logger.warn("AniCefApp", "请确保使用 ./gradlew :app:desktop:run 运行应用")
            throw RuntimeException("JCEF 不可用，需要 JBR (JetBrains Runtime) 运行时，请使用 ./gradlew :app:desktop:run 运行")
        }
        val cefApp = lock.withLock {
            if (appInstance != null) return
            Logger.debug("AniCefApp", "初始化 CEF, cache=${cacheDir.absolutePath}")
            val finalCacheDir = if (checkLockFile(cacheDir)) cacheDir
            else cacheDir.parentFile.resolve("${cacheDir.nameWithoutExtension}-${System.currentTimeMillis()}")
            try {
                val cls = Class.forName("org.cef.CefSettings")
                val settings = cls.getConstructor().newInstance()
                cls.getField("windowless_rendering_enabled").set(settings, true)
                cls.getField("cache_path").set(settings, finalCacheDir.absolutePath)
                cls.getField("log_severity").set(settings, cls.getField("LOGSEVERITY_DISABLE").get(null))
                val appCls = Class.forName("org.cef.CefApp")
                appCls.getMethod("startup", Array<String>::class.java).invoke(null, emptyArray<String>())
                val app = appCls.getMethod("getInstance", Array<String>::class.java, cls)
                    .invoke(null, emptyArray<String>(), settings)
                Logger.debug("AniCefApp", "CefApp 实例创建成功")
                Runtime.getRuntime().addShutdownHook(Thread {
                    SwingUtilities.invokeLater {
                        try { appCls.getMethod("dispose").invoke(app) } catch (_: Exception) {}
                    }
                })
                appInstance = app; app
            } catch (e: Exception) {
                Logger.error("AniCefApp", "CEF 创建失败: ${e.message}", e); throw e
            }
        }
        try {
            withTimeout(15000L) {
                suspendCancellableCoroutine<Unit> { cont ->
                    val appCls = Class.forName("org.cef.CefApp")
                    val hCls = Class.forName("org.cef.callback.CefAppInitializationHandler")
                    val h = Proxy.newProxyInstance(hCls.classLoader, arrayOf(hCls),
                        java.lang.reflect.InvocationHandler { _, _, args ->
                            if (args?.getOrNull(0).toString().contains("INITIALIZED")) cont.resume(Unit) {}; null
                        })
                    appCls.getMethod("onInitialization", hCls).invoke(cefApp, h)
                }
            }
            Logger.debug("AniCefApp", "JCEF 初始化成功")
        } catch (_: TimeoutCancellationException) { throw RuntimeException("JCEF 初始化超时") }
    }

    private fun checkLockFile(cacheDir: File): Boolean {
        if (!cacheDir.exists()) return true
        val f = File(cacheDir, "lockfile")
        if (!f.exists() || !f.isFile) return true
        return try { Files.delete(f.toPath()); true } catch (e: IOException) { false }
    }

    fun createClient(): Any? {
        val app = appInstance ?: return null
        return try { Class.forName("org.cef.CefApp").getMethod("createClient").invoke(app) }
        catch (e: Exception) { Logger.error("AniCefApp", "创建客户端失败: ${e.message}", e); null }
    }

    fun dispose() {
        val app = appInstance ?: return
        try { Class.forName("org.cef.CefApp").getMethod("dispose").invoke(app) } catch (_: Exception) {}
        appInstance = null
    }
}
